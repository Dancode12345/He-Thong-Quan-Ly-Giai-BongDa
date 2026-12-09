package vn.goalazo.dao.results;

import vn.goalazo.config.Database;
import vn.goalazo.security.Viewer;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.service.results.*;
import vn.goalazo.model.results.MatchResult;
import java.sql.*;
import java.util.*;
import static vn.goalazo.service.results.ResultRules.require;

/** All writes share the transaction of the selected match and the audit insert. */
public final class ResultStore {
    public static final Set<String> ORGANIZER=Set.of("admin","secretary");
    public record Scope(long id,long competition,String status,boolean organizer,boolean referee,boolean coach){}
    public record Match(long id,long home,long away,String stage,String status,Long next){}
    @FunctionalInterface public interface Tx<T>{T run(Connection c)throws SQLException;}
    public static <T> T tx(Tx<T> work)throws SQLException{
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{T result=work.run(c);c.commit();return result;}catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    private static PreparedStatement statement(Connection c,String sql,Object... args)throws SQLException{
        PreparedStatement p=c.prepareStatement(sql);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);return p;
    }
    public static List<Map<String,Object>> rows(Connection c,String sql,Object... args)throws SQLException{
        try(var p=statement(c,sql,args);var r=p.executeQuery()){
            var data=new ArrayList<Map<String,Object>>();var meta=r.getMetaData();while(r.next()){
                Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=meta.getColumnCount();i++)row.put(meta.getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));data.add(row);
            }return data;
        }
    }
    public static Map<String,Object> one(Connection c,String sql,Object...args)throws SQLException{
        var data=rows(c,sql,args);require(data.size()==1,"Không tìm thấy bản ghi hợp lệ.");return data.get(0);
    }
    public static int change(Connection c,String sql,Object...args)throws SQLException{try(var p=statement(c,sql,args)){return p.executeUpdate();}}
    public static long scalar(Connection c,String sql,Object...args)throws SQLException{try(var p=statement(c,sql,args);var r=p.executeQuery()){if(!r.next())throw new SQLException("No scalar result");return r.getLong(1);}}
    public static long num(Map<String,Object> row,String key){Object v=row.get(key);return v==null?0:((Number)v).longValue();}
    public static String str(Map<String,Object> row,String key){return Objects.toString(row.get(key),"");}
    public static boolean bit(Map<String,Object> row,String key){return Boolean.TRUE.equals(row.get(key))||"1".equals(str(row,key));}
    public static void permitted(boolean ok){if(!ok)throw new SecurityException("Không có quyền trong phạm vi này.");}
    public static void audit(Connection c,Viewer actor,String action,String entity,long key,String ip)throws SQLException{
        AuthDao.audit(c,actor.id(),action,entity,key,ip);
    }
    public static Scope scope(Connection c,Viewer v,long id)throws SQLException{
        return scope(c,v,id,false);
    }
    /** Reload identity and permissions inside the write transaction, then lock the season. */
    public static Viewer writeViewer(Connection c,Viewer previous)throws SQLException{
        Viewer current=AuthDao.refresh(c,previous);permitted(current!=null);return current;
    }
    public static Scope writeScope(Connection c,Viewer v,long id)throws SQLException{return scope(c,v,id,true);}
    private static boolean assignedRole(Viewer v,long competition,long season,String role){
        return v.grants().stream().anyMatch(g->role.equals(g.role())&&g.competition()!=null&&g.competition()==competition
            &&(g.season()==null||g.season()==season));
    }
    private static Scope scope(Connection c,Viewer v,long id,boolean lock)throws SQLException{
        permitted(v!=null);
        var s=one(c,"SELECT season_id,competition_id,status FROM dbo.seasons "+(lock?"WITH (UPDLOCK,HOLDLOCK) ":"")+"WHERE season_id=?",id);
        long comp=num(s,"competition_id");
        Scope scope=new Scope(id,comp,str(s,"status"),v.allows(comp,id,ORGANIZER),assignedRole(v,comp,id,"referee"),assignedRole(v,comp,id,"coach"));
        permitted(scope.organizer||scope.referee||scope.coach);return scope;
    }
    public static List<Map<String,Object>> seasons(Connection c,Viewer v)throws SQLException{
        permitted(v!=null);var all=rows(c,"SELECT s.season_id,s.competition_id,s.name,c.name AS competition FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id ORDER BY s.start_date DESC,s.season_id DESC");
        return all.stream().filter(s->v.allows(num(s,"competition_id"),num(s,"season_id"),Set.of("admin","secretary","referee","coach"))).toList();
    }
    public static Match match(Connection c,Scope s,long id,boolean lock)throws SQLException{
        var m=one(c,"SELECT match_id,home_team_id,away_team_id,stage,status,next_match_id FROM dbo.matches "+(lock?"WITH (UPDLOCK,HOLDLOCK) ":"")+"WHERE match_id=? AND season_id=?",id,s.id);
        return new Match(id,num(m,"home_team_id"),num(m,"away_team_id"),str(m,"stage"),str(m,"status"),m.get("next_match_id")==null?null:num(m,"next_match_id"));
    }
    public static boolean referee(Connection c,Scope s,Match m,Viewer v)throws SQLException{
        return s.referee&&scalar(c,"SELECT COUNT(*) FROM dbo.match_officials WHERE match_id=? AND user_id=? AND official_role='referee' AND status IN ('assigned','confirmed')",m.id,v.id())>0;
    }
    public static boolean coach(Connection c,Scope s,Match m,Viewer v)throws SQLException{
        return s.coach&&scalar(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND coach_user_id=? AND status='approved' AND team_id IN (?,?)",s.id,v.id(),m.home,m.away)>0;
    }
    public static List<Map<String,Object>> matches(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"""
            SELECT m.match_id,m.stage,m.status,m.home_score,m.away_score,h.name AS home_name,a.name AS away_name,
              COALESCE(r.review_state,'none') AS review_state
            FROM dbo.matches m JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.status='approved'
            JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.status='approved'
            LEFT JOIN dbo.match_reports r ON r.match_id=m.match_id
            WHERE m.season_id=? AND (?=1 OR (?=1 AND EXISTS(SELECT 1 FROM dbo.match_officials o WHERE o.match_id=m.match_id AND o.user_id=? AND o.official_role='referee' AND o.status IN ('assigned','confirmed'))) OR (?=1 AND ? IN (h.coach_user_id,a.coach_user_id)))
            ORDER BY m.scheduled_at,m.match_id
            """,s.id,s.organizer?1:0,s.referee?1:0,v.id(),s.coach?1:0,v.id());
    }
    public static Map<String,Object> report(Connection c,long matchId)throws SQLException{
        var data=rows(c,"SELECT * FROM dbo.match_reports WHERE match_id=?",matchId);return data.isEmpty()?Map.of():data.get(0);
    }
    /** Legacy finished matches can have no report; new reviewed matches must be locked and approved. */
    public static boolean official(Match match,Map<String,Object> report){
        return "finished".equals(match.status())&&(report.isEmpty()||("approved".equals(str(report,"review_state"))&&bit(report,"is_locked")));
    }
    public static boolean editable(Map<String,Object> report){return report.isEmpty()||(!bit(report,"is_locked")&&Set.of("draft","returned").contains(str(report,"review_state")));}
    public static void active(Scope s,Match m){require("ongoing".equals(s.status)&&"live".equals(m.status),"Trận phải đang thi đấu và giải đang diễn ra.");}
    public static void approvedTeams(Connection c,Scope s,Match m)throws SQLException{
        require(m.home!=m.away&&scalar(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND status='approved' AND team_id IN (?,?)",s.id,m.home,m.away)==2,"Hai đội phải đã được duyệt.");
    }
    public static long id(String s){try{long n=Long.parseLong(s);if(n>0)return n;}catch(RuntimeException e){}throw new IllegalArgumentException("Mã không hợp lệ.");}
    public static int integer(String raw,int min,int max,String field){try{int n=Integer.parseInt(raw);if(n>=min&&n<=max)return n;}catch(RuntimeException e){}throw new IllegalArgumentException(field+" không hợp lệ.");}
    public static String text(String raw,int max,boolean mandatory){String v=Objects.toString(raw,"").strip();require(v.length()<=max&&(!mandatory||!v.isEmpty()),"Nội dung không hợp lệ.");return v;}
    public void execute(Viewer previous,long season,long matchId,String action,Map<String,String[]> form,String ip)throws SQLException{
        tx(c->{Viewer v=writeViewer(c,previous);Scope s=writeScope(c,v,season);Match m=match(c,s,matchId,true);
            boolean ref=referee(c,s,m,v);permitted(s.organizer||ref);approvedTeams(c,s,m);
            Map<String,Object> report=report(c,m.id);String state=str(report,"review_state");
            require(action!=null,"Thiếu thao tác.");
            switch(action){
                case "start" -> {permitted(s.organizer||ref);require("ongoing".equals(s.status),"Giải chưa bắt đầu.");ResultRules.transition(m.status,"live");require(editable(report),"Biên bản không còn chỉnh sửa được.");
                    require(scalar(c,"""
                        SELECT COUNT(*) FROM dbo.match_lineups l
                        JOIN dbo.matches m ON m.match_id=l.match_id
                        JOIN dbo.disciplinary_cases d ON d.player_id=l.player_id AND d.team_id=l.team_id AND d.season_id=m.season_id
                        WHERE l.match_id=? AND l.approved_at IS NOT NULL AND d.status='decided'
                          AND d.served_matches<d.ban_matches
                          AND (d.effective_from IS NULL OR d.effective_from<=COALESCE(m.scheduled_at,SYSDATETIME()))
                        """,m.id)==0,"Đội hình còn cầu thủ đang chịu án treo giò.");
                    change(c,"UPDATE dbo.matches SET status='live' WHERE match_id=?",m.id);}
                case "save", "submit" -> {
                    permitted(ref||s.organizer);active(s,m);require(editable(report),"Biên bản đã gửi hoặc đã khóa.");
                    String type=param(form,"resultType");Integer ph=null,pa=null;Long forfeiting=null;int fg=0;
                    if("penalty".equals(type)){ph=integer(param(form,"penaltyHome"),0,99,"Luân lưu đội nhà");pa=integer(param(form,"penaltyAway"),0,99,"Luân lưu đội khách");}
                    if("forfeit".equals(type)){forfeiting=id(param(form,"forfeiting"));fg=integer(param(form,"forfeitGoals"),1,99,"Bàn xử thua");}
                    int h="forfeit".equals(type)?0:integer(param(form,"home"),0,99,"Bàn đội nhà"),a="forfeit".equals(type)?0:integer(param(form,"away"),0,99,"Bàn đội khách");
                    MatchResult r=ResultRules.resolve(m.home,m.away,m.stage,type,h,a,ph,pa,forfeiting,fg,text(param(form,"reason"),1000,false));
                    boolean submit=action.equals("submit");String summary=text(param(form,"summary"),4000,submit);
                    if(report.isEmpty())change(c,"INSERT dbo.match_reports(match_id,review_state) VALUES(?,'draft')",m.id);
                    change(c,"""
                        UPDATE dbo.match_reports SET proposed_home=?,proposed_away=?,proposed_type=?,proposed_penalty_home=?,proposed_penalty_away=?,proposed_winner=?,result_reason=?,summary=?,review_state=?,
                        submitted_by=?,submitted_at=CASE WHEN ?=1 THEN SYSDATETIME() ELSE NULL END,approved_by=NULL,approved_at=NULL,is_locked=0 WHERE match_id=?
                        """,r.home(),r.away(),r.type(),r.penaltyHome(),r.penaltyAway(),r.winner(),r.reason(),summary,submit?"submitted":"draft",submit?v.id():null,submit?1:0,m.id);
                }
                case "return" -> {permitted(s.organizer);active(s,m);require(state.equals("submitted")&&!bit(report,"is_locked"),"Chỉ trả lại biên bản chờ duyệt.");change(c,"UPDATE dbo.match_reports SET review_state='returned',review_note=?,submitted_at=NULL,submitted_by=NULL WHERE match_id=?",text(param(form,"reviewNote"),1000,true),m.id);}
                case "approve" -> {
                    permitted(s.organizer);active(s,m);require(state.equals("submitted")&&!bit(report,"is_locked"),"Biên bản chưa gửi hoặc đã khóa.");
                    require(num(report,"submitted_by")!=v.id(),"Người gửi không tự duyệt biên bản.");
                    String type=str(report,"proposed_type");Long winner=report.get("proposed_winner")==null?null:num(report,"proposed_winner");
                    require(report.get("proposed_home")!=null&&report.get("proposed_away")!=null,"Chưa có tỷ số đề xuất.");
                    int h=(int)num(report,"proposed_home"),a=(int)num(report,"proposed_away");Integer ph=report.get("proposed_penalty_home")==null?null:(int)num(report,"proposed_penalty_home"),pa=report.get("proposed_penalty_away")==null?null:(int)num(report,"proposed_penalty_away");
                    Long forfeiting="forfeit".equals(type)&&winner!=null?(winner==m.home?m.away:m.home):null;
                    MatchResult checked=ResultRules.resolve(m.home,m.away,m.stage,type,h,a,ph,pa,forfeiting,Math.max(h,a),str(report,"result_reason"));
                    require(Objects.equals(winner,checked.winner())&&h==checked.home()&&a==checked.away()
                        &&Objects.equals(ph,checked.penaltyHome())&&Objects.equals(pa,checked.penaltyAway()),"Kết quả đề xuất không nhất quán.");
                    change(c,"UPDATE dbo.matches SET home_score=?,away_score=?,penalty_home=?,penalty_away=?,result_type=?,winner_team_id=?,status='finished' WHERE match_id=?",checked.home(),checked.away(),checked.penaltyHome(),checked.penaltyAway(),checked.type(),checked.winner(),m.id);
                    change(c,"UPDATE dbo.match_reports SET review_state='approved',approved_by=?,approved_at=SYSDATETIME(),is_locked=1 WHERE match_id=?",v.id(),m.id);
                    // Fixture owner consumes winner_team_id; no automatic modification of later fixtures here.
                }
                case "reopen" -> {
                    permitted(s.organizer);require("ongoing".equals(s.status)&&"finished".equals(m.status)&&state.equals("approved")&&bit(report,"is_locked"),"Chỉ mở khóa kết quả đã duyệt trong mùa đang diễn ra.");
                    require(m.next==null,"Có trận tiếp theo; cần phối hợp xử lý nhánh đấu trước.");
                    require(scalar(c,"SELECT (SELECT COUNT(*) FROM dbo.disciplinary_cases WHERE match_id=?)+(SELECT COUNT(*) FROM dbo.appeals WHERE match_id=?)+(SELECT COUNT(*) FROM dbo.result_ban_served WHERE match_id=?)",m.id,m.id,m.id)==0,"Có kỷ luật/khiếu nại liên quan; cần xử lý trước khi mở khóa.");
                    change(c,"UPDATE dbo.matches SET status='live',home_score=NULL,away_score=NULL,penalty_home=NULL,penalty_away=NULL,winner_team_id=NULL,result_type='normal' WHERE match_id=?",m.id);
                    change(c,"UPDATE dbo.match_reports SET review_state='returned',review_note=?,approved_at=NULL,approved_by=NULL,submitted_at=NULL,submitted_by=NULL,is_locked=0 WHERE match_id=?",text(param(form,"reviewNote"),1000,true),m.id);
                }
                case "card", "substitution", "undoEvent" -> {permitted(s.organizer||ref);active(s,m);require(editable(report),"Biên bản đã gửi hoặc khóa.");MatchEvents.apply(c,m,v,action,form);}
                default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
            }
            audit(c,v,"RESULT_"+action.toUpperCase(Locale.ROOT),"matches",m.id,ip);return null;
        });
    }
    public static String param(Map<String,String[]> f,String key){String[] v=f.get(key);return v!=null&&v.length==1?v[0]:null;}
}
