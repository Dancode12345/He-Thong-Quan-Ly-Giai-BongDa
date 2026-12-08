package vn.goalazo.dao.competitions;

import vn.goalazo.config.Database;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.competitions.CompetitionRules;
import vn.goalazo.service.competitions.CompetitionProfile;
import static vn.goalazo.service.competitions.CompetitionRules.*;
import java.sql.*;
import java.util.*;

public final class CompetitionAdminDao {
    private static final Set<String> ORGANIZER=Set.of("admin","secretary");
    private static final Set<String> ADMIN=Set.of("admin");
    public record Overview(List<List<String>> competitions,List<List<String>> seasons,List<List<String>> venues,List<List<String>> announcements){}
    private static void organizer(Viewer v){if(v==null||!v.isOrganizer())throw new SecurityException();}
    private static void global(Viewer v){if(!v.isSuperAdmin())throw new SecurityException();}
    private static void allowed(Viewer v,long comp,Long season,Set<String> roles){if(!v.allows(comp,season,roles))throw new SecurityException();}
    private static boolean seesCompetition(Viewer v,long comp){
        return v.isSuperAdmin()||v.grants().stream().anyMatch(g->g.competition()!=null&&g.competition()==comp&&ORGANIZER.contains(g.role()));
    }
    private static List<List<String>> rows(Connection c,String sql,Object... args)throws SQLException{
        List<List<String>> result=new ArrayList<>();
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(15);
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(ResultSet r=p.executeQuery()){int n=r.getMetaData().getColumnCount();while(r.next()){
                List<String> row=new ArrayList<>(n);
                for(int i=1;i<=n;i++)row.add(Objects.toString(r.getString(i),""));
                result.add(row);
            }}
        }
        return result;
    }
    private static long insert(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(15);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("No inserted row");return r.getLong(1);}
        }
    }
    private static void update(Connection c,String sql,Object... args)throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(15);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            if(p.executeUpdate()!=1)throw new IllegalArgumentException("Bản ghi không tồn tại hoặc đã thay đổi.");
        }
    }
    private static List<String> one(Connection c,String sql,Object... args)throws SQLException{
        var result=rows(c,sql,args);if(result.size()!=1)throw new IllegalArgumentException("Không tìm thấy bản ghi.");return result.get(0);
    }
    private static long count(Connection c,String sql,Object... args)throws SQLException{return Long.parseLong(one(c,sql,args).get(0));}
    private static List<String> season(Connection c,long id)throws SQLException{
        return one(c,"SELECT competition_id,status,CAST(COALESCE(is_published,CASE WHEN status IN ('scheduled','ongoing','finished') THEN 1 ELSE 0 END) AS int),CAST(registration_closed AS int),CAST(registration_online AS int),CAST(is_demo AS int) FROM dbo.seasons WITH (UPDLOCK,HOLDLOCK) WHERE season_id=?",id);
    }
    private static boolean locked(Connection c,long season)throws SQLException{
        return count(c,"SELECT COUNT_BIG(*) FROM dbo.teams WHERE season_id=?",season)>0
            ||count(c,"SELECT COUNT_BIG(*) FROM dbo.[groups] WHERE season_id=?",season)>0
            ||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",season)>0;
    }
    public Overview overview(Viewer previous)throws SQLException{
        try(Connection c=Database.open()){
            Viewer v=AuthDao.refresh(c,previous);organizer(v);
            List<List<String>> comps=new ArrayList<>(),seasons=new ArrayList<>(),announcements=new ArrayList<>();
            for(var r:rows(c,"SELECT competition_id,name,organizer,description FROM dbo.competitions ORDER BY name,competition_id")){
                long comp=Long.parseLong(r.get(0));
                if(seesCompetition(v,comp)){r.add(Boolean.toString(v.allows(comp,null,ADMIN)));comps.add(r);}
            }
            for(var r:rows(c,"""
                SELECT s.season_id,s.competition_id,s.name,CONVERT(nvarchar(10),s.start_date,23),CONVERT(nvarchar(10),s.end_date,23),
                    s.format,s.players_per_side,s.points_win,s.points_draw,s.points_loss,s.tiebreak_rules,s.status,
                    CAST(s.registration_closed AS int),c.name,
                    CASE WHEN EXISTS(SELECT 1 FROM dbo.teams t WHERE t.season_id=s.season_id)
                       OR EXISTS(SELECT 1 FROM dbo.[groups] g WHERE g.season_id=s.season_id)
                       OR EXISTS(SELECT 1 FROM dbo.matches m WHERE m.season_id=s.season_id) THEN 1 ELSE 0 END,
                    CASE WHEN s.status='finished' THEN (SELECT MAX(t.name) FROM dbo.matches m JOIN dbo.teams t ON t.team_id=m.winner_team_id AND t.season_id=m.season_id WHERE m.season_id=s.season_id AND m.stage='final' AND m.status='finished' HAVING COUNT(*)=1) ELSE NULL END,
                    (SELECT COUNT_BIG(*) FROM dbo.teams t WHERE t.season_id=s.season_id AND t.status='approved'),
                    (SELECT COUNT_BIG(*) FROM dbo.matches m WHERE m.season_id=s.season_id AND m.status<>'cancelled'),c.organizer,s.venue_text,CAST(COALESCE(s.is_published,CASE WHEN s.status IN ('scheduled','ongoing','finished') THEN 1 ELSE 0 END) AS int),CAST(s.registration_online AS int),CAST(s.is_demo AS int),
                    JSON_VALUE(s.competition_profile,'$.type'),JSON_VALUE(s.competition_profile,'$.customType'),JSON_VALUE(s.competition_profile,'$.ageCategory'),JSON_VALUE(s.competition_profile,'$.ageLimit'),JSON_VALUE(s.competition_profile,'$.audience'),JSON_VALUE(s.competition_profile,'$.customAudience'),JSON_VALUE(s.competition_profile,'$.division'),JSON_VALUE(s.competition_profile,'$.rosterLimit'),c.description
                FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id ORDER BY s.start_date DESC,s.season_id DESC
                """)){
                long id=Long.parseLong(r.get(0)),comp=Long.parseLong(r.get(1));
                if(v.allows(comp,id,ORGANIZER)){
                    r.add(15,Boolean.toString(v.allows(comp,id,ADMIN)));
                    r.add(16,ruleKey(r.get(10)));
                    r.add(Boolean.toString(v.allows(comp,null,ADMIN)));
                    seasons.add(r);
                }
            }
            for(var r:rows(c,"""
                SELECT n.news_id,s.competition_id,s.season_id,n.title,n.status,n.content,CONVERT(nvarchar(19),n.published_at,120),s.name,c.name
                FROM dbo.news n JOIN dbo.seasons s ON s.season_id=n.season_id
                JOIN dbo.competitions c ON c.competition_id=s.competition_id
                WHERE n.category='announcement' ORDER BY n.news_id DESC
                """)){
                if(v.allows(Long.parseLong(r.get(1)),Long.parseLong(r.get(2)),ORGANIZER))announcements.add(r);
            }
            return new Overview(comps,seasons,rows(c,"""
                SELECT venue_id,name,address,ward,surface,CAST(is_active AS int),open_hours,
                  JSON_VALUE(CASE WHEN ISJSON(open_hours)=1 THEN open_hours ELSE NULL END,'$.daily.start'),JSON_VALUE(CASE WHEN ISJSON(open_hours)=1 THEN open_hours ELSE NULL END,'$.daily.end')
                FROM dbo.venues ORDER BY name,venue_id
                """),announcements.stream().limit(200).toList());
        }
    }
    public void execute(Viewer previous,String action,Map<String,String[]> params,String ip)throws SQLException{
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer v=AuthDao.refresh(c,previous);organizer(v);
                String entity,event;long entityId;
                if("tournament_create".equals(action)||"tournament_update".equals(action)){
                    boolean create="tournament_create".equals(action);
                    if(create)global(v);
                    long sid=create?0:id(param(params,"seasonId"));
                    var old=create?null:season(c,sid);
                    long comp=create?0:Long.parseLong(old.get(0));
                    if(!create){
                        allowed(v,comp,sid,ADMIN);
                        if(Set.of("finished","cancelled").contains(old.get(1)))throw new IllegalArgumentException("Giải đã kết thúc hoặc bị hủy.");
                    }
                    String name=required(param(params,"competitionName"),160,"Tên giải");
                    String org=optional(param(params,"organizer"),160,"Đơn vị tổ chức");
                    String venue=optional(param(params,"venue"),180,"Địa điểm");
                    String seasonName=required(param(params,"name"),80,"Mùa giải");
                    if(create){
                        comp=insert(c,"INSERT dbo.competitions(name,organizer) OUTPUT INSERTED.competition_id VALUES(?,?)",name,Objects.toString(org,""));
                    }else{
                        var current=one(c,"SELECT name,organizer FROM dbo.competitions WITH(UPDLOCK,HOLDLOCK) WHERE competition_id=?",comp);
                        if(!Objects.equals(name,current.get(0))||!Objects.equals(Objects.toString(org,""),current.get(1))){
                            allowed(v,comp,null,ADMIN);
                            update(c,"UPDATE dbo.competitions SET name=?,organizer=? WHERE competition_id=?",name,Objects.toString(org,""),comp);
                        }
                    }
                    boolean lock=!create&&(!Set.of("draft","scheduled").contains(old.get(1))||locked(c,sid));
                    if(lock){
                        update(c,"UPDATE dbo.seasons SET name=?,venue_text=? WHERE season_id=?",seasonName,venue,sid);
                    }else{
                        String type=param(params,"type");
                        // Old unclassified seasons can keep their existing profile; new tournaments require a type.
                        boolean legacy=!create&&(type==null||type.isBlank())&&count(c,"SELECT COUNT_BIG(*) FROM dbo.seasons WHERE season_id=? AND competition_profile IS NULL",sid)==1;
                        CompetitionProfile profile=legacy?null:CompetitionProfile.parse(params);
                        String players=profile==null?param(params,"players"):Integer.toString(profile.playersPerSide());
                        String rule=param(params,"rule");
                        boolean retainRule=!create&&"custom".equals(rule);
                        if(retainRule)rule="standard";
                        var config=CompetitionRules.season(seasonName,param(params,"start"),param(params,"end"),param(params,"format"),players,
                            param(params,"win"),param(params,"draw"),param(params,"loss"),rule);
                        String tiebreak=retainRule?one(c,"SELECT tiebreak_rules FROM dbo.seasons WHERE season_id=?",sid).get(0):config.tiebreak();
                        if(tiebreak.isBlank())tiebreak=null;
                        java.sql.Date start=java.sql.Date.valueOf(config.start()),end=config.end()==null?null:java.sql.Date.valueOf(config.end());
                        if(create)sid=insert(c,"""
                            INSERT dbo.seasons(competition_id,name,start_date,end_date,format,players_per_side,points_win,points_draw,points_loss,tiebreak_rules,registration_closed,venue_text,competition_profile,is_published)
                            OUTPUT INSERTED.season_id VALUES(?,?,?,?,?,?,?,?,?,?,1,?,?,0)
                            """,comp,seasonName,start,end,config.format(),config.players(),config.win(),config.draw(),config.loss(),tiebreak,venue,profile.json());
                        else update(c,"""
                            UPDATE dbo.seasons SET name=?,start_date=?,end_date=?,format=?,players_per_side=?,points_win=?,points_draw=?,points_loss=?,tiebreak_rules=?,venue_text=?,competition_profile=? WHERE season_id=?
                            """,seasonName,start,end,config.format(),config.players(),config.win(),config.draw(),config.loss(),tiebreak,venue,profile==null?null:profile.json(),sid);
                    }
                    if(create)AuthDao.audit(c,v.id(),"COMPETITION_CREATED","competitions",comp,ip);
                    entity="seasons";entityId=sid;event=create?"SEASON_CREATED":"SEASON_CONFIGURED";
                }else if("tournament_action".equals(action)){
                    long sid=id(param(params,"seasonId"));var old=season(c,sid);
                    allowed(v,Long.parseLong(old.get(0)),sid,ADMIN);
                    String operation=Objects.toString(param(params,"operation"),""),status=old.get(1);
                    switch(operation){
                        case "open_registration" -> {
                            if(!Set.of("draft","scheduled").contains(status)||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",sid)>0)
                                throw new IllegalArgumentException("Không thể mở đăng ký khi đã lập lịch hoặc giải đã bắt đầu.");
                            update(c,"UPDATE dbo.seasons SET status='scheduled',registration_closed=0,is_published=COALESCE(is_published,CASE WHEN status='scheduled' THEN 1 ELSE 0 END) WHERE season_id=?",sid);
                        }
                        case "close_registration" -> {
                            if(!"scheduled".equals(status))throw new IllegalArgumentException("Giải không ở giai đoạn đăng ký.");
                            update(c,"UPDATE dbo.seasons SET registration_closed=1,registration_online=0 WHERE season_id=?",sid);
                        }
                        case "publish" -> {
                            if(!Set.of("scheduled","ongoing","finished").contains(status)||"1".equals(old.get(5)))throw new IllegalArgumentException("Giải chưa đủ điều kiện công bố.");
                            update(c,"UPDATE dbo.seasons SET is_published=1 WHERE season_id=?",sid);
                        }
                        case "unpublish" -> update(c,"UPDATE dbo.seasons SET is_published=0,registration_online=0 WHERE season_id=?",sid);
                        case "registration_enable" -> {
                            if(!"scheduled".equals(status)||!"1".equals(old.get(2))||!"0".equals(old.get(3))||"1".equals(old.get(5)))throw new IllegalArgumentException("Cần mở đăng ký và công bố giải trước.");
                            update(c,"UPDATE dbo.seasons SET registration_online=1 WHERE season_id=?",sid);
                        }
                        case "registration_disable" -> update(c,"UPDATE dbo.seasons SET registration_online=0 WHERE season_id=?",sid);
                        case "start" -> {
                            if(!"scheduled".equals(status)||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status<>'cancelled'",sid)==0)throw new IllegalArgumentException("Cần lập ít nhất một trận trước khi bắt đầu.");
                            if(count(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND status='pending'",sid)>0)throw new IllegalArgumentException("Còn đội chờ duyệt.");
                            if(count(c,"SELECT COUNT_BIG(*) FROM dbo.teams t JOIN dbo.seasons s ON s.season_id=t.season_id WHERE t.season_id=? AND t.status='approved' AND (SELECT COUNT(*) FROM dbo.players p WHERE p.team_id=t.team_id AND p.eligible=1 AND p.jersey_number IS NOT NULL)<s.players_per_side",sid)>0)throw new IllegalArgumentException("Đội đã duyệt chưa đủ cầu thủ hợp lệ.");
                            update(c,"UPDATE dbo.seasons SET status='ongoing',registration_closed=1,registration_online=0 WHERE season_id=?",sid);
                        }
                        case "finish" -> {
                            if(!"ongoing".equals(status)||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status='finished'",sid)==0||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status NOT IN ('finished','cancelled')",sid)>0)throw new IllegalArgumentException("Cần hoàn tất các trận đấu đã lập.");
                            if(count(c,"SELECT COUNT_BIG(*) FROM dbo.seasons s WHERE s.season_id=? AND s.format IN ('groups','knockout') AND NOT EXISTS(SELECT 1 FROM dbo.matches m WHERE m.season_id=s.season_id AND m.stage='final' AND m.status='finished' AND m.winner_team_id IS NOT NULL)",sid)>0)throw new IllegalArgumentException("Cần có kết quả chung kết.");
                            update(c,"UPDATE dbo.seasons SET status='finished',registration_closed=1,registration_online=0 WHERE season_id=?",sid);
                        }
                        case "cancel" -> {
                            if(!Set.of("draft","scheduled").contains(status)||count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",sid)>0)throw new IllegalArgumentException("Không thể hủy giải đã lập lịch.");
                            update(c,"UPDATE dbo.seasons SET status='cancelled',registration_closed=1,registration_online=0,is_published=0 WHERE season_id=?",sid);
                        }
                        case "mark_demo" -> {
                            global(v);if(!"finished".equals(status))throw new IllegalArgumentException("Chỉ đánh dấu giải đã kết thúc.");
                            update(c,"UPDATE dbo.seasons SET is_demo=1,is_published=0,registration_online=0 WHERE season_id=?",sid);
                        }
                        default -> throw new IllegalArgumentException("Thao tác giải đấu không hợp lệ.");
                    }
                    entity="seasons";entityId=sid;event="TOURNAMENT_"+operation.toUpperCase(Locale.ROOT);
                }else if("competition_create".equals(action)||"competition_update".equals(action)){
                    boolean create="competition_create".equals(action);
                    long comp=create?0:id(param(params,"competitionId"));
                    if(create)global(v);else allowed(v,comp,null,ADMIN);
                    String name=required(param(params,"name"),200,"Tên giải"),org=required(param(params,"organizer"),200,"Đơn vị tổ chức"),desc=optional(param(params,"description"),3000,"Mô tả");
                    if(create)comp=insert(c,"INSERT dbo.competitions(name,organizer,description) OUTPUT INSERTED.competition_id VALUES(?,?,?)",name,org,desc);
                    else update(c,"UPDATE dbo.competitions SET name=?,organizer=?,description=? WHERE competition_id=?",name,org,desc,comp);
                    entity="competitions";entityId=comp;event=create?"COMPETITION_CREATED":"COMPETITION_UPDATED";
                }else if("season_create".equals(action)||"season_update".equals(action)){
                    boolean create="season_create".equals(action);
                    long sid=create?0:id(param(params,"seasonId"));
                    List<String> old=create?null:season(c,sid);
                    long comp=create?id(param(params,"competitionId")):Long.parseLong(old.get(0));
                    allowed(v,comp,create?null:sid,ADMIN);
                    if(!create&&count(c,"SELECT COUNT_BIG(*) FROM dbo.seasons WHERE season_id=? AND competition_profile IS NOT NULL",sid)>0)throw new IllegalArgumentException("Dùng biểu mẫu chỉnh sửa giải đấu mới.");
                    if(!create&&(!Set.of("draft","scheduled").contains(old.get(1))||locked(c,sid)))throw new IllegalArgumentException("Không thể đổi cấu hình khi mùa đã diễn ra hoặc đã có đội, bảng hay trận đấu.");
                    var s=CompetitionRules.season(param(params,"name"),param(params,"start"),param(params,"end"),param(params,"format"),param(params,"players"),param(params,"win"),param(params,"draw"),param(params,"loss"),param(params,"rule"));
                    java.sql.Date start=java.sql.Date.valueOf(s.start()),end=s.end()==null?null:java.sql.Date.valueOf(s.end());
                    if(create)sid=insert(c,"""
                        INSERT dbo.seasons(competition_id,name,start_date,end_date,format,players_per_side,points_win,points_draw,points_loss,tiebreak_rules)
                        OUTPUT INSERTED.season_id VALUES(?,?,?,?,?,?,?,?,?,?)
                        """,comp,s.name(),start,end,s.format(),s.players(),s.win(),s.draw(),s.loss(),s.tiebreak());
                    else update(c,"""
                        UPDATE dbo.seasons SET name=?,start_date=?,end_date=?,format=?,players_per_side=?,points_win=?,points_draw=?,points_loss=?,tiebreak_rules=?
                        WHERE season_id=?
                        """,s.name(),start,end,s.format(),s.players(),s.win(),s.draw(),s.loss(),s.tiebreak(),sid);
                    entity="seasons";entityId=sid;event=create?"SEASON_CREATED":"SEASON_CONFIGURED";
                }else if("season_registration".equals(action)){
                    long sid=id(param(params,"seasonId"));var old=season(c,sid);
                    allowed(v,Long.parseLong(old.get(0)),sid,ADMIN);
                    if(!"scheduled".equals(old.get(1)))throw new IllegalArgumentException("Chỉ thay đổi đăng ký khi mùa giải sắp diễn ra.");
                    String state=param(params,"closed");
                    if(!"0".equals(state)&&!"1".equals(state))throw new IllegalArgumentException("Trạng thái đăng ký không hợp lệ.");
                    if("0".equals(state)&&count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",sid)>0)throw new IllegalArgumentException("Đã lập lịch, không mở lại đăng ký.");
                    update(c,"UPDATE dbo.seasons SET registration_closed=?,registration_online=0 WHERE season_id=?","1".equals(state),sid);
                    entity="seasons";entityId=sid;event="REGISTRATION_CHANGED";
                }else if("season_status".equals(action)){
                    long sid=id(param(params,"seasonId"));var old=season(c,sid);
                    long comp=Long.parseLong(old.get(0));allowed(v,comp,sid,ADMIN);
                    String status=param(params,"status");
                    long total=count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=?",sid);
                    long unfinished=count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status NOT IN ('finished','cancelled')",sid);
                    long finished=count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status='finished'",sid);
                    if(!"cancelled".equals(status))throw new IllegalArgumentException("Dùng thao tác điều hành giải đấu mới.");
                    if("ongoing".equals(status)&&count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE season_id=? AND status<>'cancelled'",sid)==0)throw new IllegalArgumentException("Cần lập ít nhất một trận trước khi bắt đầu.");
                    if(!transition(old.get(1),status,total,unfinished,finished))throw new IllegalArgumentException("Chuyển trạng thái không hợp lệ. Cần hoàn tất các trận đấu trước khi kết thúc mùa.");
                    update(c,"UPDATE dbo.seasons SET status=?,registration_closed=CASE WHEN ? IN ('ongoing','finished','cancelled') THEN 1 ELSE registration_closed END,registration_online=0 WHERE season_id=?",status,status,sid);
                    entity="seasons";entityId=sid;event="SEASON_STATUS_CHANGED";
                }else if("venue_create".equals(action)||"venue_update".equals(action)){
                    global(v);boolean create="venue_create".equals(action);
                    long venue=create?0:id(param(params,"venueId"));
                    String name=required(param(params,"name"),150,"Tên sân"),address=optional(param(params,"address"),255,"Địa chỉ"),ward=optional(param(params,"ward"),120,"Phường/xã"),surface=optional(param(params,"surface"),60,"Mặt sân");
                    String open=hours(param(params,"open"),param(params,"close"));
                    boolean active="1".equals(param(params,"active"));
                    if(create)venue=insert(c,"INSERT dbo.venues(name,address,ward,surface,open_hours,is_active) OUTPUT INSERTED.venue_id VALUES(?,?,?,?,?,?)",name,address,ward,surface,open,active);
                    else{
                        one(c,"SELECT venue_id FROM dbo.venues WITH (UPDLOCK,HOLDLOCK) WHERE venue_id=?",venue);
                        if(!active&&count(c,"SELECT COUNT_BIG(*) FROM dbo.matches WHERE venue_id=? AND status IN ('upcoming','live')",venue)>0)throw new IllegalArgumentException("Sân còn trận chưa kết thúc, không thể ngừng hoạt động.");
                        boolean replaceHours="1".equals(param(params,"replaceHours"));
                        update(c,"UPDATE dbo.venues SET name=?,address=?,ward=?,surface=?,open_hours=CASE WHEN ?=1 THEN ? ELSE open_hours END,is_active=? WHERE venue_id=?",name,address,ward,surface,replaceHours?1:0,open,active,venue);
                    }
                    entity="venues";entityId=venue;event=create?"VENUE_CREATED":"VENUE_UPDATED";
                }else if("announcement_create".equals(action)||"announcement_update".equals(action)||"announcement_status".equals(action)){
                    boolean create="announcement_create".equals(action);
                    long nid=create?0:id(param(params,"newsId"));
                    var old=create?null:one(c,"SELECT season_id,status FROM dbo.news WITH (UPDLOCK,HOLDLOCK) WHERE news_id=? AND category='announcement' AND season_id IS NOT NULL",nid);
                    long sid=create?id(param(params,"seasonId")):Long.parseLong(old.get(0));
                    var scope=season(c,sid);allowed(v,Long.parseLong(scope.get(0)),sid,ORGANIZER);
                    if("announcement_status".equals(action)){
                        String status=param(params,"status");
                        if(!Set.of("draft","published","hidden").contains(Objects.toString(status,"")))throw new IllegalArgumentException("Trạng thái thông báo không hợp lệ.");
                        if("published".equals(status)&&!Set.of("scheduled","ongoing","finished").contains(scope.get(1)))throw new IllegalArgumentException("Công bố mùa giải trước khi đăng thông báo.");
                        update(c,"UPDATE dbo.news SET status=?,published_at=CASE WHEN ?='published' THEN CURRENT_TIMESTAMP ELSE published_at END,updated_at=CURRENT_TIMESTAMP WHERE news_id=? AND category='announcement'",status,status,nid);
                        event="ANNOUNCEMENT_STATUS_CHANGED";
                    }else{
                        String title=required(param(params,"title"),255,"Tiêu đề"),content=required(param(params,"content"),10000,"Nội dung");
                        if(create)nid=insert(c,"INSERT dbo.news(season_id,author_id,title,slug,category,content) OUTPUT INSERTED.news_id VALUES(?,?,?,?,N'announcement',?)",sid,v.id(),title,"announcement-"+UUID.randomUUID(),content);
                        else update(c,"UPDATE dbo.news SET title=?,content=?,updated_at=CURRENT_TIMESTAMP WHERE news_id=? AND category='announcement'",title,content,nid);
                        event=create?"ANNOUNCEMENT_CREATED":"ANNOUNCEMENT_UPDATED";
                    }
                    entity="news";entityId=nid;
                }else throw new IllegalArgumentException("Thao tác không hợp lệ.");
                AuthDao.audit(c,v.id(),event,entity,entityId,ip);
                c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    private static String param(Map<String,String[]> map,String key){String[] v=map.get(key);return v!=null&&v.length==1?v[0]:null;}
}
