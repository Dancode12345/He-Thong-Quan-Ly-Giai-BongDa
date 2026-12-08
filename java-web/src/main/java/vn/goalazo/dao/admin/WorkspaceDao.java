package vn.goalazo.dao.admin;

import vn.goalazo.config.Database;
import vn.goalazo.dao.teams.*;
import vn.goalazo.model.teams.TeamsActor;
import vn.goalazo.service.teams.*;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.competitions.RoundRobin;
import static vn.goalazo.service.competitions.CompetitionRules.*;
import java.sql.*;
import java.util.*;
import java.time.*;

public final class WorkspaceDao {
    private static final Set<String> ORGANIZER=Set.of("admin","secretary"), ADMIN=Set.of("admin");
    public record Scope(long id,long competition,String label,String status,String format,boolean closed,boolean online,boolean published,int players,int roster){
        public long getId(){return id;} public String getLabel(){return label;} public String getStatus(){return status;}
        public String getFormat(){return format;} public boolean isClosed(){return closed;}
        public int getPlayers(){return players;} public int getRoster(){return roster;}
    }
    public record Page(List<Scope> seasons,Scope selected,boolean editable,boolean rosterEditable,Map<String,List<List<String>>> data){}
    private static List<List<String>> rows(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(15);p.setMaxRows(10000);
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(ResultSet r=p.executeQuery()){
                var list=new ArrayList<List<String>>();
                while(r.next()){var row=new ArrayList<String>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.add(Objects.toString(r.getString(i),""));list.add(row);}
                return list;
            }
        }
    }
    private static List<String> one(Connection c,String sql,Object... args)throws SQLException{
        var r=rows(c,sql,args);if(r.size()!=1)throw new IllegalArgumentException("Không tìm thấy dữ liệu thuộc giải.");return r.get(0);
    }
    private static long count(Connection c,String sql,Object... args)throws SQLException{return Long.parseLong(one(c,sql,args).get(0));}
    private static void update(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){p.setQueryTimeout(15);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Dữ liệu đã thay đổi hoặc không tồn tại.");}
    }
    private static long insert(Connection c,String sql,Object... args)throws SQLException{return Long.parseLong(one(c,sql,args).get(0));}
    private static List<Scope> scopes(Connection c,Viewer v)throws SQLException{
        if(v==null||!v.isOrganizer())throw new SecurityException();
        var list=new ArrayList<Scope>();
        for(var r:rows(c,"""
            SELECT s.season_id,s.competition_id,CONCAT(c.name,N' — ',s.name),s.status,s.format,
            CAST(s.registration_closed AS int),CAST(s.registration_online AS int),
            CAST(COALESCE(s.is_published,CASE WHEN s.status IN ('scheduled','ongoing','finished') THEN 1 ELSE 0 END) AS int),
            s.players_per_side,COALESCE(TRY_CONVERT(int,JSON_VALUE(s.competition_profile,'$.rosterLimit')),32)
            FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id
            ORDER BY CASE s.status WHEN 'ongoing' THEN 0 WHEN 'scheduled' THEN 1 WHEN 'draft' THEN 2 ELSE 3 END,s.start_date DESC,s.season_id DESC
            """)){
            long sid=Long.parseLong(r.get(0)),cid=Long.parseLong(r.get(1));
            if(v.allows(cid,sid,ORGANIZER))list.add(new Scope(sid,cid,r.get(2),r.get(3),r.get(4),"1".equals(r.get(5)),"1".equals(r.get(6)),"1".equals(r.get(7)),Integer.parseInt(r.get(8)),Integer.parseInt(r.get(9))));
        }return list;
    }
    private static Scope select(List<Scope> scopes,String raw){
        if(raw==null||raw.isBlank())return scopes.isEmpty()?null:scopes.get(0);
        long sid=id(raw);return scopes.stream().filter(s->s.id==sid).findFirst().orElseThrow(SecurityException::new);
    }
    private static void requireFinalRoster(Connection c,Scope s)throws SQLException{
        require(count(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND status='approved'",s.id)>=2,"Cần ít nhất hai đội đã duyệt.");
        require(count(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND status='pending'",s.id)==0,"Còn đội chờ duyệt.");
        require(count(c,"""
            SELECT COUNT(*) FROM dbo.teams t WHERE t.season_id=? AND t.status='approved'
            AND ((SELECT COUNT(*) FROM dbo.players p WHERE p.team_id=t.team_id AND p.eligible=1 AND p.jersey_number IS NOT NULL)<?
            OR (SELECT COUNT(*) FROM dbo.players p WHERE p.team_id=t.team_id)>?)
            """,s.id,s.players,s.roster)==0,"Danh sách cầu thủ chưa đủ điều kiện hoặc vượt giới hạn.");
    }
    private static boolean rosterOpen(Connection c,Scope s)throws SQLException{
        return Set.of("draft","scheduled").contains(s.status)&&count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",s.id)==0;
    }
    public Page load(Viewer old,String kind,String raw)throws SQLException{
        try(Connection c=Database.open()){
            Viewer v=AuthDao.refresh(c,old);var all=scopes(c,v);Scope s=select(all,raw);var data=new LinkedHashMap<String,List<List<String>>>();
            if(s==null)return new Page(all,null,false,false,data);
            boolean admin=v.allows(s.competition,s.id,ADMIN),roster=admin&&rosterOpen(c,s);
            if(kind.equals("roster")||kind.equals("fixtures")){
                data.put("teams",rows(c,"""
                    SELECT t.team_id,t.name,t.short_name,t.city,t.coach_name,t.status,COALESCE(g.code,N'—'),
                    (SELECT COUNT_BIG(*) FROM dbo.players p WHERE p.team_id=t.team_id),t.group_id
                    FROM dbo.teams t LEFT JOIN dbo.[groups] g ON g.group_id=t.group_id
                    WHERE t.season_id=? ORDER BY t.name
                    """,s.id));
                data.put("groups",rows(c,"SELECT group_id,code,name FROM dbo.[groups] WHERE season_id=? ORDER BY sort_order,code",s.id));
            }
            if(kind.equals("roster")){
                data.put("players",rows(c,"""
                    SELECT p.player_id,p.full_name,p.jersey_number,p.position,CAST(p.eligible AS int),t.name,t.team_id
                    FROM dbo.players p JOIN dbo.teams t ON t.team_id=p.team_id WHERE t.season_id=?
                    ORDER BY t.name,p.jersey_number,p.full_name
                    """,s.id));
            }
            if(kind.equals("fixtures")||kind.equals("staff")){
                data.put("matches",rows(c,"""
                    SELECT m.match_id,COALESCE(h.name,N'Chưa xác định'),COALESCE(a.name,N'Chưa xác định'),m.stage,m.round_number,
                    CONVERT(nvarchar(16),m.scheduled_at,126),COALESCE(v.name,N'Chưa có sân'),m.status,
                    m.home_score,m.away_score,m.venue_id,m.home_team_id,m.away_team_id
                    FROM dbo.matches m LEFT JOIN dbo.teams h ON h.team_id=m.home_team_id LEFT JOIN dbo.teams a ON a.team_id=m.away_team_id
                    LEFT JOIN dbo.venues v ON v.venue_id=m.venue_id WHERE m.season_id=?
                    ORDER BY m.round_number,m.scheduled_at,m.match_id
                    """,s.id));
                data.put("venues",rows(c,"SELECT venue_id,name FROM dbo.venues WHERE is_active=1 ORDER BY name"));
            }
            if(kind.equals("content")){
                data.put("news",rows(c,"SELECT news_id,title,category,status,content FROM dbo.news WHERE season_id=? ORDER BY news_id DESC",s.id));
                data.put("regulations",rows(c,"SELECT regulation_id,title,status,content,version,CONVERT(nvarchar(10),effective_at,23) FROM dbo.regulations WHERE season_id=? ORDER BY title,version DESC",s.id));
            }
            if(kind.equals("staff")){
                data.put("officials",rows(c,"""
                    SELECT o.official_id,u.full_name,u.username,o.official_role,o.status,COALESCE(h.name,N'—'),COALESCE(a.name,N'—')
                    FROM dbo.match_officials o JOIN dbo.users u ON u.user_id=o.user_id JOIN dbo.matches m ON m.match_id=o.match_id
                    LEFT JOIN dbo.teams h ON h.team_id=m.home_team_id LEFT JOIN dbo.teams a ON a.team_id=m.away_team_id WHERE m.season_id=?
                    ORDER BY o.official_id DESC
                    """,s.id));
                data.put("referees",rows(c,"""
                    SELECT DISTINCT u.user_id,u.username,COALESCE(u.full_name,u.username) FROM dbo.users u JOIN dbo.user_roles r ON r.user_id=u.user_id
                    WHERE u.is_active=1 AND r.role='referee' AND r.competition_id=? AND (r.season_id IS NULL OR r.season_id=?) ORDER BY u.username
                    """,s.competition,s.id));
            }
            return new Page(all,s,admin,roster,data);
        }
    }
    private static String param(Map<String,String[]> p,String k){String[] v=p.get(k);return v!=null&&v.length==1?v[0]:null;}
    private static void require(boolean b,String msg){if(!b)throw new IllegalArgumentException(msg);}
    private static void guardRoster(Connection c,Scope s)throws SQLException{require(rosterOpen(c,s),"Đã có lịch hoặc giải đã bắt đầu. Không thể sửa hồ sơ đội/cầu thủ.");}
    private static void approved(Connection c,Scope s,long tid)throws SQLException{
        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.teams WHERE team_id=? AND season_id=? AND status='approved'",tid,s.id)==1,"Đội chưa được duyệt hoặc không thuộc giải.");
    }
    private static List<String> match(Connection c,Scope s,long mid)throws SQLException{
        return one(c,"SELECT status,stage,home_team_id,away_team_id,CONVERT(nvarchar(19),scheduled_at,126) FROM dbo.matches WITH (UPDLOCK,HOLDLOCK) WHERE match_id=? AND season_id=?",mid,s.id);
    }
    private static Timestamp time(String raw){
        try{return Timestamp.valueOf(LocalDateTime.parse(required(raw,19,"Giờ thi đấu")));}catch(RuntimeException e){throw new IllegalArgumentException("Giờ thi đấu không hợp lệ.");}
    }
    private static String pick(String val,Set<String> options,String msg){if(val==null||!options.contains(val))throw new IllegalArgumentException(msg);return val;}
    public void execute(Viewer old,String kind,String raw,Map<String,String[]> p,String ip)throws SQLException{
        String action=Objects.toString(param(p,"action"),"");
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer actor=AuthDao.refresh(c,old);Scope s=select(scopes(c,actor),raw);
                if(s==null||!actor.allows(s.competition,s.id,kind.equals("content")?ORGANIZER:ADMIN))throw new SecurityException();
                // Coordinate with the competition lifecycle transaction and public registration.
                one(c,"SELECT season_id FROM dbo.seasons WITH (UPDLOCK,HOLDLOCK) WHERE season_id=?",s.id);
                String entity="seasons";long key=s.id;
                switch(kind){
                case "roster" -> {
                    guardRoster(c,s);
                    TeamsActor teamsActor=new TeamsActor(actor.id(),actor.isSuperAdmin()?"super_admin":"admin",s.competition,s.id);
                    TeamService teamsService=new TeamService(new JdbcTeamDao(),new JdbcPlayerDao());
                    PlayerService playersService=new PlayerService(new JdbcTeamDao(),new JdbcPlayerDao());
                    switch(action){
                    case "team_create" -> {
                        try{key=TeamsJdbc.join(c,()->teamsService.registerTeam(teamsActor,s.id,param(p,"name"),param(p,"short"),param(p,"city"),null,null,param(p,"coach"),null).getTeamId());}
                        catch(IllegalStateException e){throw new IllegalArgumentException(e.getMessage());}entity="teams";
                    }
                    case "team_review" -> {
                        long tid=id(param(p,"teamId"));
                        require(count(c,"SELECT COUNT(*) FROM dbo.teams WHERE team_id=? AND season_id=?",tid,s.id)==1,"Đội không thuộc giải.");
                        try{TeamsJdbc.join(c,()->teamsService.reviewTeam(teamsActor,tid,param(p,"status"),param(p,"note")));}catch(IllegalStateException e){throw new IllegalArgumentException(e.getMessage());}
                        key=tid;entity="teams";
                    }
                    case "group_create" -> {
                        require("groups".equals(s.format),"Chỉ thể thức vòng bảng có bảng đấu.");
                        String code=required(param(p,"code"),10,"Mã bảng").toUpperCase(Locale.ROOT);
                        key=insert(c,"INSERT dbo.[groups](season_id,code,name) OUTPUT INSERTED.group_id VALUES(?,?,?)",s.id,code,"Bảng "+code);entity="groups";
                    }
                    case "team_group" -> {
                        require("groups".equals(s.format),"Giải không chia bảng.");
                        key=id(param(p,"teamId"));approved(c,s,key);
                        long gid=id(param(p,"groupId"));require(count(c,"SELECT COUNT_BIG(*) FROM dbo.[groups] WHERE group_id=? AND season_id=? AND is_locked=0",gid,s.id)==1,"Bảng không hợp lệ hoặc đã khóa.");
                        update(c,"UPDATE dbo.teams SET group_id=? WHERE team_id=? AND season_id=?",gid,key,s.id);entity="teams";
                    }
                    case "player_create" -> {
                        long tid=id(param(p,"teamId"));approved(c,s,tid);
                        String birth=param(p,"birth");LocalDate date;
                        try{date=birth==null||birth.isBlank()?null:LocalDate.parse(birth);}catch(RuntimeException e){throw new IllegalArgumentException("Ngày sinh không hợp lệ.");}
                        int jersey=number(param(p,"jersey"),1,99,"Số áo");
                        try{key=TeamsJdbc.join(c,()->playersService.registerPlayer(teamsActor,tid,param(p,"name"),date,param(p,"position"),jersey).getPlayerId());}
                        catch(IllegalStateException e){throw new IllegalArgumentException(e.getMessage());}entity="players";
                    }
                    case "player_eligibility" -> throw new IllegalArgumentException("Dùng Hồ sơ cầu thủ để thẩm định giấy tờ; không đổi trực tiếp điều kiện thi đấu.");
                    default -> throw new IllegalArgumentException("Thao tác đội/cầu thủ không hợp lệ.");
                    }
                }
                case "fixtures" -> {
                    require(Set.of("draft","scheduled","ongoing").contains(s.status),"Giải đã khóa.");
                    switch(action){
                    case "generate" -> {
                        require("scheduled".equals(s.status)&&s.closed,"Đóng đăng ký trước khi sinh lịch.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",s.id)==0,"Giải đã có lịch.");
                        require(Set.of("groups","roundrobin","double_roundrobin").contains(s.format),"Vòng loại trực tiếp cần tạo cặp đấu thủ công.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.teams WHERE season_id=? AND status='pending'",s.id)==0,"Còn đội chờ duyệt.");
                        requireFinalRoster(c,s);
                        var partitions=new LinkedHashMap<Long,List<Long>>();
                        for(var r:rows(c,"SELECT team_id,group_id FROM dbo.teams WHERE season_id=? AND status='approved' ORDER BY team_id",s.id)){
                            Long group=null;if("groups".equals(s.format)){require(!r.get(1).isEmpty(),"Còn đội chưa chia bảng.");group=Long.parseLong(r.get(1));}
                            partitions.computeIfAbsent(group,x->new ArrayList<>()).add(Long.parseLong(r.get(0)));
                        }
                        require(!partitions.isEmpty(),"Chưa có đội đã duyệt.");
                        for(var e:partitions.entrySet())for(var pair:RoundRobin.generate(e.getValue(),"double_roundrobin".equals(s.format))){
                            insert(c,"INSERT dbo.matches(season_id,group_id,home_team_id,away_team_id,round_number,stage) OUTPUT INSERTED.match_id VALUES(?,?,?,?,?,?)",s.id,e.getKey(),pair.home(),pair.away(),pair.round(),e.getKey()==null?"roundrobin":"group");
                        }
                    }
                    case "match_create" -> {
                        require("scheduled".equals(s.status)||"ongoing".equals(s.status),"Mở giải trước khi tạo trận.");
                        require(s.closed,"Đóng đăng ký trước khi lập lịch.");
                        requireFinalRoster(c,s);
                        long home=id(param(p,"home")),away=id(param(p,"away"));require(home!=away,"Hai đội phải khác nhau.");approved(c,s,home);approved(c,s,away);
                        String stage=pick(param(p,"stage"),Set.of("quarterfinal","semifinal","final"),"Chỉ thêm trận loại trực tiếp thủ công.");
                        require(Set.of("groups","knockout").contains(s.format),"Thể thức không có vòng loại trực tiếp.");
                        if("groups".equals(s.format))require(count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND stage='group' AND status='finished'",s.id)>0&&count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND stage='group' AND status NOT IN ('finished','cancelled')",s.id)==0,"Hoàn thành vòng bảng trước.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND stage=? AND status<>'cancelled' AND (home_team_id IN (?,?) OR away_team_id IN (?,?))",s.id,stage,home,away,home,away)==0,"Một đội đã có trận tại vòng này.");
                        if("final".equals(stage))require(count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND stage='final' AND status<>'cancelled'",s.id)==0,"Đã có chung kết.");
                        key=insert(c,"INSERT dbo.matches(season_id,home_team_id,away_team_id,stage,round_number) OUTPUT INSERTED.match_id VALUES(?,?,?,?,?)",s.id,home,away,stage,number(param(p,"round"),1,99,"Vòng"));entity="matches";
                    }
                    case "schedule" -> {
                        key=id(param(p,"matchId"));var m=match(c,s,key);require("upcoming".equals(m.get(0)),"Chỉ đổi lịch trận chưa đá.");
                        require(!m.get(2).isEmpty()&&!m.get(3).isEmpty(),"Chưa xác định đủ hai đội.");
                        Timestamp at=time(param(p,"kickoff"));long venue=id(param(p,"venue"));
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.venues WHERE venue_id=? AND is_active=1",venue)==1,"Sân không hoạt động.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE match_id<>? AND status IN ('upcoming','live') AND scheduled_at=? AND (venue_id=? OR home_team_id IN (?,?) OR away_team_id IN (?,?))",key,at,venue,Long.valueOf(m.get(2)),Long.valueOf(m.get(3)),Long.valueOf(m.get(2)),Long.valueOf(m.get(3)))==0,"Trùng giờ sân hoặc đội.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.match_officials o JOIN dbo.match_officials other ON other.user_id=o.user_id JOIN dbo.matches m ON m.match_id=other.match_id WHERE o.match_id=? AND o.status<>'cancelled' AND other.status<>'cancelled' AND m.match_id<>? AND m.status IN ('upcoming','live') AND m.scheduled_at=?",key,key,at)==0,"Trọng tài trùng giờ.");
                        update(c,"UPDATE dbo.matches SET scheduled_at=?,venue_id=? WHERE match_id=? AND season_id=?",at,venue,key,s.id);entity="matches";
                    }
                    case "result" -> {
                        require("ongoing".equals(s.status),"Giải chưa bắt đầu.");
                        key=id(param(p,"matchId"));var m=match(c,s,key);require(Set.of("upcoming","live").contains(m.get(0))&&!m.get(2).isEmpty()&&!m.get(3).isEmpty(),"Trận không thể cập nhật.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.match_reports WHERE match_id=? AND (is_locked=1 OR submitted_at IS NOT NULL)",key)==0&&count(c,"SELECT COUNT_BIG(*) FROM dbo.match_events WHERE match_id=?",key)==0,"Trận đã có biên bản hoặc diễn biến; dùng module kết quả chi tiết.");
                        int hs=number(param(p,"homeScore"),0,99,"Bàn thắng đội nhà"),as=number(param(p,"awayScore"),0,99,"Bàn thắng đội khách");
                        Long winner=hs>as?Long.valueOf(m.get(2)):hs<as?Long.valueOf(m.get(3)):null;Integer ph=null,pa=null;String type="normal";
                        if(winner==null&&Set.of("quarterfinal","semifinal","final").contains(m.get(1))){
                            ph=number(param(p,"penaltyHome"),0,99,"Luân lưu đội nhà");pa=number(param(p,"penaltyAway"),0,99,"Luân lưu đội khách");require(!ph.equals(pa),"Luân lưu phải phân thắng bại.");winner=Long.valueOf(ph>pa?m.get(2):m.get(3));type="penalty";
                        }
                        update(c,"UPDATE dbo.matches SET home_score=?,away_score=?,penalty_home=?,penalty_away=?,winner_team_id=?,result_type=?,status='finished' WHERE match_id=? AND season_id=?",hs,as,ph,pa,winner,type,key,s.id);entity="matches";
                    }
                    default -> throw new IllegalArgumentException("Thao tác lịch/kết quả không hợp lệ.");
                    }
                }
                case "content" -> {
                    switch(action){
                    case "news_create" -> {key=insert(c,"INSERT dbo.news(season_id,author_id,title,slug,category,content) OUTPUT INSERTED.news_id VALUES(?,?,?,?,?,?)",s.id,actor.id(),required(param(p,"title"),255,"Tiêu đề"),"news-"+UUID.randomUUID(),pick(param(p,"category"),Set.of("news","announcement"),"Loại tin không hợp lệ."),required(param(p,"content"),10000,"Nội dung"));entity="news";}
                    case "news_edit" -> {key=id(param(p,"newsId"));update(c,"UPDATE dbo.news SET title=?,content=?,updated_at=CURRENT_TIMESTAMP WHERE news_id=? AND season_id=?",required(param(p,"title"),255,"Tiêu đề"),required(param(p,"content"),10000,"Nội dung"),key,s.id);entity="news";}
                    case "news_status" -> {key=id(param(p,"newsId"));String state=pick(param(p,"status"),Set.of("published","hidden"),"Trạng thái không hợp lệ.");if("published".equals(state))require(s.published,"Công bố giải trước.");update(c,"UPDATE dbo.news SET status=?,published_at=CASE WHEN ?='published' THEN CURRENT_TIMESTAMP ELSE published_at END,updated_at=CURRENT_TIMESTAMP WHERE news_id=? AND season_id=?",state,state,key,s.id);entity="news";}
                    case "regulation_create" -> {key=insert(c,"INSERT dbo.regulations(season_id,title,content,updated_by) OUTPUT INSERTED.regulation_id VALUES(?,?,?,?)",s.id,required(param(p,"title"),255,"Tiêu đề"),required(param(p,"content"),10000,"Nội dung"),actor.id());entity="regulations";}
                    case "regulation_edit" -> {key=id(param(p,"regulationId"));update(c,"UPDATE dbo.regulations SET title=?,content=?,updated_by=? WHERE regulation_id=? AND season_id=? AND status<>'published'",required(param(p,"title"),255,"Tiêu đề"),required(param(p,"content"),10000,"Nội dung"),actor.id(),key,s.id);entity="regulations";}
                    case "regulation_status" -> {key=id(param(p,"regulationId"));String state=pick(param(p,"status"),Set.of("published","hidden"),"Trạng thái không hợp lệ.");if("published".equals(state))require(s.published,"Công bố giải trước.");update(c,"UPDATE dbo.regulations SET status=?,effective_at=CASE WHEN ?='published' THEN CAST(CURRENT_TIMESTAMP AS date) ELSE effective_at END,updated_by=? WHERE regulation_id=? AND season_id=?",state,state,actor.id(),key,s.id);entity="regulations";}
                    default -> throw new IllegalArgumentException("Thao tác nội dung không hợp lệ.");
                    }
                }
                case "staff" -> {
                    require(!Set.of("finished","cancelled").contains(s.status),"Giải đã khóa.");
                    if("assign".equals(action)){
                        long mid=id(param(p,"matchId")),uid=id(param(p,"userId"));var m=match(c,s,mid);require("upcoming".equals(m.get(0)),"Chỉ phân công trận chưa đá.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.user_roles r JOIN dbo.users u ON u.user_id=r.user_id WHERE r.user_id=? AND u.is_active=1 AND r.role='referee' AND r.competition_id=? AND (r.season_id IS NULL OR r.season_id=?)",uid,s.competition,s.id)>0,"Tài khoản chưa có quyền trọng tài giải này.");
                        if(!m.get(4).isEmpty())require(count(c,"SELECT COUNT_BIG(*) FROM dbo.match_officials o JOIN dbo.matches m ON m.match_id=o.match_id WHERE o.user_id=? AND o.status<>'cancelled' AND m.match_id<>? AND m.status IN ('upcoming','live') AND m.scheduled_at=?",uid,mid,time(m.get(4)))==0,"Trọng tài trùng giờ.");
                        String role=pick(param(p,"role"),Set.of("referee","assistant","supervisor"),"Nhiệm vụ không hợp lệ.");
                        require(count(c,"SELECT COUNT_BIG(*) FROM dbo.match_officials WHERE match_id=? AND user_id=? AND status<>'cancelled'",mid,uid)==0,"Tài khoản đã được phân công trận này.");
                        if("referee".equals(role))require(count(c,"SELECT COUNT_BIG(*) FROM dbo.match_officials WHERE match_id=? AND official_role='referee' AND status<>'cancelled'",mid)==0,"Trận đã có trọng tài chính.");
                        var existing=rows(c,"SELECT official_id FROM dbo.match_officials WHERE match_id=? AND user_id=? AND official_role=?",mid,uid,role);
                        if(existing.isEmpty())key=insert(c,"INSERT dbo.match_officials(match_id,user_id,official_role,assigned_by) OUTPUT INSERTED.official_id VALUES(?,?,?,?)",mid,uid,role,actor.id());
                        else{key=Long.parseLong(existing.get(0).get(0));update(c,"UPDATE dbo.match_officials SET status='assigned',assigned_by=? WHERE official_id=? AND status='cancelled'",actor.id(),key);}
                    }else if("unassign".equals(action)){
                        key=id(param(p,"officialId"));update(c,"UPDATE o SET status='cancelled' FROM dbo.match_officials o JOIN dbo.matches m ON m.match_id=o.match_id WHERE o.official_id=? AND m.season_id=? AND m.status='upcoming'",key,s.id);
                    }else throw new IllegalArgumentException("Thao tác phân công không hợp lệ.");entity="match_officials";
                }
                default -> throw new IllegalArgumentException("Khu vực không hợp lệ.");
                }
                AuthDao.audit(c,actor.id(),("WORKSPACE_"+action.toUpperCase(Locale.ROOT)),entity,key,ip);c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
