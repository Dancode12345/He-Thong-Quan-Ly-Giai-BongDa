package vn.goalazo.dao.results;
import java.sql.*;
import java.util.*;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.discipline.DisciplineRules;
import static vn.goalazo.dao.results.ResultStore.*;
import static vn.goalazo.service.results.ResultRules.require;

/** MOD-06-02. Does not write goal/own_goal events owned by statistics. */
public final class MatchEvents {
    private MatchEvents(){}
    public static List<Map<String,Object>> lineup(Connection c,long match)throws SQLException{return rows(c,"""
        SELECT l.player_id,l.team_id,l.match_status,p.full_name,p.jersey_number,t.name AS team_name
        FROM dbo.match_lineups l JOIN dbo.players p ON p.player_id=l.player_id AND p.team_id=l.team_id
        JOIN dbo.teams t ON t.team_id=l.team_id WHERE l.match_id=? AND l.approved_at IS NOT NULL AND p.eligible=1 ORDER BY t.name,p.jersey_number,p.full_name
        """,match);}
    public static List<Map<String,Object>> events(Connection c,long match)throws SQLException{return rows(c,"""
        SELECT e.event_id,e.event_type,e.minute,e.is_valid,t.name AS team_name,p.full_name AS player_name,q.full_name AS related_name,
          CASE WHEN EXISTS(SELECT 1 FROM dbo.result_event_state s WHERE s.event_id=e.event_id)
                AND NOT EXISTS(SELECT 1 FROM dbo.match_events newer WHERE newer.match_id=e.match_id AND newer.is_valid=1 AND newer.event_id>e.event_id)
               THEN 1 ELSE 0 END AS can_undo
        FROM dbo.match_events e JOIN dbo.teams t ON t.team_id=e.team_id LEFT JOIN dbo.players p ON p.player_id=e.player_id
        LEFT JOIN dbo.players q ON q.player_id=e.related_player_id WHERE e.match_id=? AND e.is_valid=1 ORDER BY e.minute,e.event_id
        """,match);}
    private static Map<String,Object> player(Connection c,Match m,long p)throws SQLException{
        var r=one(c,"SELECT l.team_id,l.match_status FROM dbo.match_lineups l WITH(UPDLOCK,HOLDLOCK) JOIN dbo.players p ON p.player_id=l.player_id AND p.team_id=l.team_id WHERE l.match_id=? AND l.player_id=? AND l.approved_at IS NOT NULL AND p.eligible=1",m.id(),p);
        require(num(r,"team_id")==m.home()||num(r,"team_id")==m.away(),"Cầu thủ không thuộc hai đội.");return r;
    }
    static void apply(Connection c,Match m,Viewer v,String action,Map<String,String[]> f)throws SQLException{
        if(action.equals("undoEvent")){
            long event=id(param(f,"event"));var e=one(c,"SELECT event_id,event_type,player_id,related_player_id FROM dbo.match_events WHERE event_id=? AND match_id=? AND is_valid=1",event,m.id());
            require(scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND event_id>? AND is_valid=1",m.id(),event)==0,"Chỉ hủy sự kiện hợp lệ mới nhất; tránh làm sai diễn biến tiếp theo.");
            String type=str(e,"event_type");require(Set.of("yellow","red","substitution").contains(type),"Không hủy sự kiện bàn thắng hoặc kiến tạo tại module này.");long p=num(e,"player_id");
            var saved=one(c,"SELECT previous_state FROM dbo.result_event_state WHERE event_id=?",event);change(c,"UPDATE dbo.match_lineups SET match_status=? WHERE match_id=? AND player_id=?",str(saved,"previous_state"),m.id(),p);
            if(type.equals("substitution"))change(c,"UPDATE dbo.match_lineups SET match_status='bench' WHERE match_id=? AND player_id=?",m.id(),num(e,"related_player_id"));
            change(c,"UPDATE dbo.match_events SET is_valid=0 WHERE event_id=?",event);return;
        }
        int minute=integer(param(f,"minute"),0,180,"Phút");long p=id(param(f,"player"));var a=player(c,m,p);long team=num(a,"team_id");String old=str(a,"match_status");
        require(scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND is_valid=1 AND minute>?",m.id(),minute)==0,"Không chèn sự kiện trước diễn biến đã ghi; chỉnh sự kiện mới nhất trước.");
        String type;Long related=null;
        if(action.equals("card")){
            type=param(f,"cardType");DisciplineRules.card(type,minute,old);
            long yellow=scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND player_id=? AND event_type='yellow' AND is_valid=1",m.id(),p);
            require(scalar(c,"SELECT COUNT(*) FROM dbo.match_events WHERE match_id=? AND player_id=? AND event_type=? AND minute=? AND is_valid=1",m.id(),p,type,minute)==0,"Thẻ đã được ghi nhận.");
            if(type.equals("red")||yellow>=1)change(c,"UPDATE dbo.match_lineups SET match_status='sent_off' WHERE match_id=? AND player_id=?",m.id(),p);
        }else{
            type="substitution";related=id(param(f,"incoming"));var b=player(c,m,related);require(team==num(b,"team_id"),"Hai cầu thủ phải cùng đội.");
            DisciplineRules.substitution(p,related,old,str(b,"match_status"),minute);
            change(c,"UPDATE dbo.match_lineups SET match_status='off_field' WHERE match_id=? AND player_id=?",m.id(),p);
            change(c,"UPDATE dbo.match_lineups SET match_status='on_field' WHERE match_id=? AND player_id=?",m.id(),related);
        }
        long event=scalar(c,"INSERT dbo.match_events(match_id,team_id,player_id,related_player_id,minute,event_type,recorded_by) OUTPUT INSERTED.event_id VALUES(?,?,?,?,?,?,?)",m.id(),team,p,related,minute,type,v.id());
        change(c,"INSERT dbo.result_event_state(event_id,previous_state) VALUES(?,?)",event,old);
    }
}
