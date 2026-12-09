package vn.goalazo.dao.statistics;

import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.statistics.GoalRules;
import static vn.goalazo.service.statistics.GoalRules.require;

/** MOD-06-01: transaction and locking contract shared with results and discipline. */
public final class GoalEventDao {
    private static final Set<String> ORGANIZER=Set.of("admin","secretary");
    private static final Set<String> REFEREE=Set.of("referee");
    private record Scope(long id,long competition,String status,boolean organizer,boolean referee){}
    private record Match(long id,long home,long away,String status){}
    public record Page(List<SeasonOption> seasons,Long season,List<Map<String,Object>> matches,Map<String,Object> selected,
                       List<Map<String,Object>> players,List<Map<String,Object>> events,boolean editable,long homeGoals,long awayGoals){}
    private static void permitted(boolean condition){if(!condition)throw new SecurityException();}
    private static PreparedStatement query(Connection c,String sql,Object... values)throws SQLException{
        PreparedStatement p=c.prepareStatement(sql);
        try{for(int i=0;i<values.length;i++){if(values[i]==null)p.setNull(i+1,Types.BIGINT);else p.setObject(i+1,values[i]);}p.setQueryTimeout(15);return p;}
        catch(SQLException e){p.close();throw e;}
    }
    private static List<Map<String,Object>> rows(Connection c,String sql,Object... values)throws SQLException{
        List<Map<String,Object>> result=new ArrayList<>();
        try(PreparedStatement p=query(c,sql,values);ResultSet r=p.executeQuery()){
            ResultSetMetaData md=r.getMetaData();while(r.next()){
                Map<String,Object> row=new LinkedHashMap<>();
                for(int i=1;i<=md.getColumnCount();i++)row.put(md.getColumnLabel(i),r.getObject(i));
                result.add(row);
            }
        }
        return result;
    }
    private static Map<String,Object> one(Connection c,String sql,Object... values)throws SQLException{
        var result=rows(c,sql,values);return result.isEmpty()?Map.of():result.get(0);
    }
    private static long number(Map<String,Object> row,String key){Object value=row.get(key);return value==null?0:((Number)value).longValue();}
    private static String string(Map<String,Object> row,String key){return Objects.toString(row.get(key),"");}
    private static boolean flag(Map<String,Object> row,String key){Object value=row.get(key);return Boolean.TRUE.equals(value)||(value instanceof Number n&&n.intValue()!=0);}
    private static long scalar(Connection c,String sql,Object... values)throws SQLException{
        try(PreparedStatement p=query(c,sql,values);ResultSet r=p.executeQuery()){
            if(!r.next())throw new SQLException("Missing scalar");return r.getLong(1);
        }
    }
    private static void change(Connection c,String sql,Object... values)throws SQLException{
        try(PreparedStatement p=query(c,sql,values)){if(p.executeUpdate()!=1)throw new SQLException("Expected one updated row");}
    }
    private static List<SeasonOption> seasons(Connection c,Viewer actor)throws SQLException{
        permitted(actor!=null);
        List<SeasonOption> list=new ArrayList<>();
        var assigned=rows(c,"SELECT DISTINCT m.season_id FROM dbo.match_officials o JOIN dbo.matches m ON m.match_id=o.match_id WHERE o.user_id=? AND o.official_role='referee' AND o.status IN ('assigned','confirmed')",actor.id());
        Set<Long> assignedSeasons=new HashSet<>();for(var row:assigned)assignedSeasons.add(number(row,"season_id"));
        for(var row:rows(c,"SELECT s.season_id,s.competition_id,CONCAT(t.name,N' — ',s.name) AS label FROM dbo.seasons s JOIN dbo.competitions t ON t.competition_id=s.competition_id ORDER BY s.start_date DESC,s.season_id DESC")){
            long s=number(row,"season_id"),comp=number(row,"competition_id");
            if(actor.allows(comp,s,ORGANIZER)||(assignedSeasons.contains(s)&&actor.allows(comp,s,REFEREE)))list.add(new SeasonOption(s,string(row,"label")));
        }
        return list;
    }
    private static Scope scope(Connection c,Viewer actor,long season,boolean lock)throws SQLException{
        var s=one(c,"SELECT competition_id,status FROM dbo.seasons "+(lock?"WITH (UPDLOCK,HOLDLOCK) ":"")+"WHERE season_id=?",season);
        permitted(actor!=null&&!s.isEmpty());
        long comp=number(s,"competition_id");
        boolean organizer=actor.allows(comp,season,ORGANIZER),ref=actor.allows(comp,season,REFEREE);
        permitted(organizer||ref);return new Scope(season,comp,string(s,"status"),organizer,ref);
    }
    private static Match match(Connection c,Scope s,long id,boolean lock)throws SQLException{
        var row=one(c,"SELECT match_id,home_team_id,away_team_id,status FROM dbo.matches "+(lock?"WITH (UPDLOCK,HOLDLOCK) ":"")+"WHERE match_id=? AND season_id=?",id,s.id());
        permitted(!row.isEmpty());long h=number(row,"home_team_id"),a=number(row,"away_team_id");
        require(h>0&&a>0&&h!=a&&scalar(c,"SELECT COUNT(*) FROM dbo.teams WHERE season_id=? AND status='approved' AND team_id IN (?,?)",s.id(),h,a)==2,"Hai đội phải được duyệt.");
        return new Match(id,h,a,string(row,"status"));
    }
    private static boolean canAccess(Connection c,Viewer actor,Scope s,Match m)throws SQLException{
        return s.organizer()||(s.referee()&&scalar(c,"SELECT COUNT(*) FROM dbo.match_officials WHERE match_id=? AND user_id=? AND official_role='referee' AND status IN ('assigned','confirmed')",m.id(),actor.id())>0);
    }
    private static boolean editable(Connection c,Scope s,Match m)throws SQLException{
        var r=one(c,"SELECT is_locked,submitted_at,approved_at FROM dbo.match_reports WHERE match_id=?",m.id());
        return GoalRules.mayEdit(s.status(),m.status(),flag(r,"is_locked"),r.get("submitted_at")!=null,r.get("approved_at")!=null);
    }
    private static GoalRules.Player player(Connection c,Match m,long id)throws SQLException{
        var p=one(c,"SELECT l.player_id,l.team_id,l.match_status,l.approved_at,p.eligible FROM dbo.match_lineups l WITH (UPDLOCK,HOLDLOCK) JOIN dbo.players p ON p.player_id=l.player_id AND p.team_id=l.team_id WHERE l.match_id=? AND l.player_id=?",m.id(),id);
        if(p.isEmpty())throw new IllegalArgumentException("Cầu thủ không thuộc đội hình trận đấu.");
        return new GoalRules.Player(id,number(p,"team_id"),p.get("approved_at")!=null,flag(p,"eligible"),string(p,"match_status"));
    }
    public Page load(Viewer actor,String rawSeason,String rawMatch)throws SQLException{
        try(Connection c=Database.open()){
            var seasons=seasons(c,actor);Long season=rawSeason==null||rawSeason.isBlank()?(seasons.isEmpty()?null:Long.valueOf(seasons.get(0).getId())):Long.valueOf(GoalRules.id(rawSeason));
            if(season==null)return new Page(seasons,null,List.of(),Map.of(),List.of(),List.of(),false,0,0);
            permitted(seasons.stream().anyMatch(x->x.getId()==season));
            Scope s=scope(c,actor,season,false);
            var matches=rows(c,"""
                SELECT m.match_id,m.status,h.name AS home_name,a.name AS away_name
                FROM dbo.matches m JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.season_id=m.season_id AND h.status='approved'
                JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.season_id=m.season_id AND a.status='approved'
                WHERE m.season_id=? AND (?=1 OR EXISTS(SELECT 1 FROM dbo.match_officials o WHERE o.match_id=m.match_id AND o.user_id=? AND o.official_role='referee' AND o.status IN ('assigned','confirmed')))
                ORDER BY CASE m.status WHEN 'live' THEN 0 WHEN 'upcoming' THEN 1 ELSE 2 END,m.scheduled_at,m.match_id
                """,season,s.organizer()?1:0,actor.id());
            if(rawMatch==null||rawMatch.isBlank())return new Page(seasons,season,matches,Map.of(),List.of(),List.of(),false,0,0);
            Match m=match(c,s,GoalRules.id(rawMatch),false);permitted(canAccess(c,actor,s,m));
            var selected=matches.stream().filter(x->number(x,"match_id")==m.id()).findFirst().orElseThrow(SecurityException::new);
            var players=rows(c,"""
                SELECT l.player_id,l.team_id,p.full_name,p.jersey_number,t.name AS team_name
                FROM dbo.match_lineups l JOIN dbo.players p ON p.player_id=l.player_id AND p.team_id=l.team_id
                JOIN dbo.teams t ON t.team_id=l.team_id
                WHERE l.match_id=? AND l.approved_at IS NOT NULL AND p.eligible=1 AND l.match_status='on_field' AND l.team_id IN (?,?)
                ORDER BY t.name,p.jersey_number,p.full_name,p.player_id
                """,m.id(),m.home(),m.away());
            var events=rows(c,"""
                SELECT e.event_id,e.minute,e.event_type,e.team_id,t.name AS team_name,p.full_name AS player_name,a.full_name AS assist_name,
                       CASE WHEN e.event_id=(SELECT MAX(x.event_id) FROM dbo.match_events x WHERE x.match_id=e.match_id AND x.is_valid=1) THEN 1 ELSE 0 END AS can_undo
                FROM dbo.match_events e JOIN dbo.teams t ON t.team_id=e.team_id
                LEFT JOIN dbo.players p ON p.player_id=e.player_id LEFT JOIN dbo.players a ON a.player_id=e.assist_player_id
                WHERE e.match_id=? AND e.is_valid=1 AND e.event_type IN ('goal','own_goal') AND e.team_id IN (?,?)
                ORDER BY e.minute,e.event_id
                """,m.id(),m.home(),m.away());
            long h=0,a=0;for(var e:events){if(GoalRules.creditedTeam(string(e,"event_type"),number(e,"team_id"),m.home(),m.away())==m.home())h++;else a++;}
            return new Page(seasons,season,matches,selected,players,events,editable(c,s,m),h,a);
        }
    }
    public void execute(Viewer previous,long season,long match,String action,String rawType,String rawMinute,String rawPlayer,String rawAssist,String rawEvent,String ip)throws SQLException{
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer actor=previous==null?null:AuthDao.refresh(c,previous);permitted(actor!=null);
                Scope s=scope(c,actor,season,true);Match m=match(c,s,match,true);
                permitted(canAccess(c,actor,s,m));require(editable(c,s,m),"Chỉ ghi sự kiện khi giải và trận đang diễn ra, biên bản chưa gửi hoặc khóa.");
                long event;
                if("record".equals(action)){
                    int minute=GoalRules.minute(rawMinute);
                    int last=(int)scalar(c,"SELECT COALESCE(MAX(minute),0) FROM dbo.match_events WHERE match_id=? AND is_valid=1",m.id());
                    var scorer=player(c,m,GoalRules.id(rawPlayer));
                    Long assistId=rawAssist==null||rawAssist.isBlank()?null:GoalRules.id(rawAssist);
                    var assist=assistId==null?null:player(c,m,assistId);
                    GoalRules.validate(rawType,minute,last,m.home(),m.away(),scorer,assist);
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND is_valid=1 AND event_type=? AND minute=? AND player_id=? AND ISNULL(assist_player_id,0)=?",m.id(),rawType,minute,scorer.id(),assistId==null?0L:assistId)==0,"Sự kiện giống hệt đã tồn tại.");
                    event=scalar(c,"INSERT dbo.match_events(match_id,team_id,player_id,assist_player_id,minute,event_type,recorded_by) OUTPUT INSERTED.event_id VALUES(?,?,?,?,?,?,?)",m.id(),scorer.team(),scorer.id(),assistId,minute,rawType,actor.id());
                }else if("undo".equals(action)){
                    event=GoalRules.id(rawEvent);
                    var row=one(c,"SELECT event_type FROM dbo.match_events WHERE event_id=? AND match_id=? AND is_valid=1",event,m.id());
                    require(GoalRules.isGoal(string(row,"event_type")),"Không tìm thấy sự kiện bàn thắng hợp lệ.");
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND is_valid=1 AND event_id>?",m.id(),event)==0,"Chỉ hủy sự kiện mới nhất trong toàn bộ diễn biến trận.");
                    change(c,"UPDATE dbo.match_events SET is_valid=0 WHERE event_id=? AND match_id=? AND is_valid=1",event,m.id());
                }else throw new IllegalArgumentException("Thao tác không hợp lệ.");
                AuthDao.audit(c,actor.id(),"STATISTICS_"+action.toUpperCase(Locale.ROOT),"match_events",event,ip);c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
}
