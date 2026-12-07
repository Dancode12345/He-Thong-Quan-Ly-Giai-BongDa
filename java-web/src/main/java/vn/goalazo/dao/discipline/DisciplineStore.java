package vn.goalazo.dao.discipline;
import vn.goalazo.security.Viewer;
import vn.goalazo.dao.results.ResultStore;
import vn.goalazo.service.discipline.DisciplineRules;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
import static vn.goalazo.dao.results.ResultStore.*;
import static vn.goalazo.service.results.ResultRules.require;

/** MOD-06-04/05. Decisions are explicit organizer actions; no implicit fines or appeal reversals. */
public final class DisciplineStore {
    public List<Map<String,Object>> teams(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"SELECT team_id,name FROM dbo.teams WHERE season_id=? AND status='approved' AND (?=1 OR (?=1 AND coach_user_id=?)) ORDER BY name",s.id(),s.organizer()?1:0,s.coach()?1:0,v.id());
    }
    public List<Map<String,Object>> players(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"""
          SELECT p.player_id,p.full_name,t.team_id,t.name AS team_name,
           SUM(CASE WHEN e.event_type='yellow' AND m.match_id IS NOT NULL AND (r.report_id IS NULL OR r.review_state='approved' AND r.is_locked=1) THEN 1 ELSE 0 END) AS yellows,
           SUM(CASE WHEN e.event_type='red' AND m.match_id IS NOT NULL AND (r.report_id IS NULL OR r.review_state='approved' AND r.is_locked=1) THEN 1 ELSE 0 END) AS reds,
           (SELECT COALESCE(SUM(CONVERT(INT,d.ban_matches)-d.served_matches),0) FROM dbo.disciplinary_cases d WHERE d.player_id=p.player_id AND d.season_id=t.season_id AND d.status='decided') AS remaining
          FROM dbo.players p JOIN dbo.teams t ON t.team_id=p.team_id
          LEFT JOIN dbo.match_events e ON e.player_id=p.player_id AND e.team_id=t.team_id AND e.is_valid=1 AND e.event_type IN ('yellow','red')
          LEFT JOIN dbo.matches m ON m.match_id=e.match_id AND m.season_id=t.season_id AND m.status='finished'
          LEFT JOIN dbo.match_reports r ON r.match_id=m.match_id
          WHERE t.season_id=? AND t.status='approved' AND (?=1 OR (?=1 AND t.coach_user_id=?))
          GROUP BY p.player_id,p.full_name,t.team_id,t.name,t.season_id ORDER BY t.name,p.full_name
          """,s.id(),s.organizer()?1:0,s.coach()?1:0,v.id());
    }
    public List<Map<String,Object>> cases(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"""
          SELECT d.case_id,d.match_id,d.violation,d.ban_matches,d.served_matches,d.fine_amount,d.status,d.effective_from,t.name AS team_name,p.full_name
          FROM dbo.disciplinary_cases d JOIN dbo.teams t ON t.team_id=d.team_id LEFT JOIN dbo.players p ON p.player_id=d.player_id
          WHERE d.season_id=? AND (?=1 OR (?=1 AND t.coach_user_id=?)) ORDER BY d.case_id DESC
          """,s.id(),s.organizer()?1:0,s.coach()?1:0,v.id());
    }
    public List<Map<String,Object>> appeals(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"""
          SELECT a.appeal_id,a.match_id,a.case_id,a.content,a.status,a.decision_text,t.name AS team_name
          FROM dbo.appeals a JOIN dbo.matches m ON m.match_id=a.match_id JOIN dbo.teams t ON t.team_id=a.team_id AND t.season_id=m.season_id
          WHERE m.season_id=? AND (?=1 OR (?=1 AND t.coach_user_id=?)) ORDER BY a.appeal_id DESC
          """,s.id(),s.organizer()?1:0,s.coach()?1:0,v.id());
    }
    public List<Map<String,Object>> finances(Connection c,Scope s,Viewer v)throws SQLException{
        return rows(c,"""
          SELECT t.team_id,t.name,COALESCE(SUM(CASE WHEN f.transaction_type='deposit' THEN f.amount ELSE 0 END),0) AS deposits,
          COALESCE(SUM(CASE WHEN f.transaction_type='fine' THEN f.amount ELSE 0 END),0) AS fines,
          COALESCE(SUM(CASE WHEN f.transaction_type='refund' THEN f.amount ELSE 0 END),0) AS refunds,
          COALESCE(SUM(CASE WHEN f.transaction_type='deposit' THEN f.amount ELSE -f.amount END),0) AS balance
          FROM dbo.teams t LEFT JOIN dbo.team_finances f ON f.team_id=t.team_id
          WHERE t.season_id=? AND t.status='approved' AND (?=1 OR (?=1 AND t.coach_user_id=?)) GROUP BY t.team_id,t.name ORDER BY t.name
          """,s.id(),s.organizer()?1:0,s.coach()?1:0,v.id());
    }
    private static Map<String,Object> team(Connection c,Scope s,long id)throws SQLException{return one(c,"SELECT team_id,coach_user_id FROM dbo.teams WITH (UPDLOCK,HOLDLOCK) WHERE team_id=? AND season_id=? AND status='approved'",id,s.id());}
    private static Map<String,Object> caseRow(Connection c,Scope s,long id)throws SQLException{return one(c,"SELECT * FROM dbo.disciplinary_cases WITH(UPDLOCK,HOLDLOCK) WHERE case_id=? AND season_id=?",id,s.id());}
    private static BigDecimal money(String raw){try{BigDecimal value=new BigDecimal(Objects.toString(raw,"0"));require(value.signum()>=0&&value.scale()<=2&&value.compareTo(new BigDecimal("9999999999.99"))<=0,"Tiền không hợp lệ.");return value;}catch(NumberFormatException e){throw new IllegalArgumentException("Tiền không hợp lệ.");}}
    private static Long optionalId(String raw){return raw==null||raw.isBlank()?null:id(raw);}
    public void execute(Viewer previous,long season,String action,Map<String,String[]> f,String ip)throws SQLException{
        tx(c->{Viewer v=writeViewer(c,previous);Scope s=writeScope(c,v,season);
            permitted(s.organizer()||(s.coach()&&"appeal".equals(action)));
            require(Set.of("ongoing","finished").contains(s.status()),"Chỉ thao tác khi giải đang hoặc đã diễn ra.");
            long key;String entity;
            require(action!=null,"Thiếu thao tác.");
            switch(action){
                case "sanction" -> {
                    permitted(s.organizer());long team=id(param(f,"team"));team(c,s,team);long player=id(param(f,"player"));
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.players WHERE team_id=? AND player_id=?",team,player)==1,"Cầu thủ sai đội.");
                    long matchId=id(param(f,"match"));Match m=match(c,s,matchId,true);
                    require("finished".equals(m.status())&&(m.home()==team||m.away()==team),"Chọn trận đã kết thúc của đội.");
                    require(official(m,report(c,matchId)),"Kết quả chưa duyệt.");
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.disciplinary_cases WHERE season_id=? AND match_id=? AND player_id=?",season,matchId,player)==0,"Đã có hồ sơ kỷ luật cầu thủ ở trận này; không phạt lặp.");
                    int ban=integer(param(f,"ban"),0,255,"Số trận treo giò");BigDecimal fine=money(param(f,"fine"));DisciplineRules.sanction(ban,fine);
                    key=scalar(c,"INSERT dbo.disciplinary_cases(season_id,match_id,team_id,player_id,violation,ban_matches,effective_from,fine_amount,status,decided_by,decided_at) OUTPUT INSERTED.case_id VALUES(?,?,?,?,?,?,SYSDATETIME(),?,'decided',?,SYSDATETIME())",season,matchId,team,player,text(param(f,"violation"),4000,true),ban,fine,v.id());
                    if(fine.signum()>0)change(c,"INSERT dbo.team_finances(team_id,case_id,transaction_type,amount,note) VALUES(?,?,'fine',?,N'Quyết định kỷ luật')",team,key,fine);entity="disciplinary_cases";
                }
                case "serve" -> {
                    permitted(s.organizer());key=id(param(f,"caseId"));var d=caseRow(c,s,key);require("decided".equals(str(d,"status")),"Hồ sơ không còn hiệu lực.");
                    long player=num(d,"player_id"),team=num(d,"team_id"),matchId=id(param(f,"match"));Match m=match(c,s,matchId,true);
                    require(player>0&&team>0&&official(m,report(c,matchId))&&(m.home()==team||m.away()==team),"Chọn trận có kết quả chính thức của đội bị phạt.");
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.matches m JOIN dbo.disciplinary_cases d ON d.case_id=? WHERE m.match_id=? AND m.scheduled_at>=d.effective_from AND m.match_id<>d.match_id",key,matchId)==1,"Trận phải sau thời điểm có hiệu lực án phạt.");
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.match_lineups WHERE match_id=? AND player_id=?",matchId,player)==0,"Cầu thủ có tên trong đội hình; kiểm tra án treo giò trước.");
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.result_ban_served b JOIN dbo.disciplinary_cases d ON d.case_id=b.case_id WHERE b.match_id=? AND d.player_id=?",matchId,player)==0,"Trận này đã được ghi chấp hành cho cầu thủ.");
                    int next=DisciplineRules.serve((int)num(d,"ban_matches"),(int)num(d,"served_matches"));
                    change(c,"INSERT dbo.result_ban_served(case_id,match_id) VALUES(?,?)",key,matchId);change(c,"UPDATE dbo.disciplinary_cases SET served_matches=? WHERE case_id=?",next,key);entity="disciplinary_cases";
                }
                case "deposit", "refund" -> {
                    permitted(s.organizer());long team=id(param(f,"team"));team(c,s,team);BigDecimal amount=money(param(f,"amount"));require(amount.signum()>0,"Số tiền phải lớn hơn 0.");
                    if(action.equals("refund")){BigDecimal bal=(BigDecimal)one(c,"SELECT COALESCE(SUM(CASE WHEN transaction_type='deposit' THEN amount ELSE -amount END),0) AS balance FROM dbo.team_finances WHERE team_id=?",team).get("balance");require(bal.compareTo(amount)>=0,"Số dư quỹ không đủ hoàn trả.");}
                    key=scalar(c,"INSERT dbo.team_finances(team_id,transaction_type,amount,note) OUTPUT INSERTED.finance_id VALUES(?,?,?,?)",team,action,amount,text(param(f,"note"),1000,true));entity="team_finances";
                }
                case "appeal" -> {
                    long team=id(param(f,"team")),matchId=id(param(f,"match"));var t=team(c,s,team);permitted(s.coach()&&num(t,"coach_user_id")==v.id());Match m=match(c,s,matchId,true);
                    require(m.home()==team||m.away()==team,"Trận không thuộc đội.");require(official(m,report(c,matchId)),"Chỉ khiếu nại kết quả đã được công nhận.");Long caseId=optionalId(param(f,"caseId"));
                    if(caseId!=null){var d=caseRow(c,s,caseId);require(num(d,"team_id")==team&&num(d,"match_id")==matchId,"Hồ sơ kỷ luật không thuộc đội/trận.");}
                    require(scalar(c,"SELECT COUNT(*) FROM dbo.appeals WHERE team_id=? AND match_id=? AND status='pending'",team,matchId)==0,"Đã có khiếu nại đang chờ xử lý.");
                    key=scalar(c,"INSERT dbo.appeals(match_id,team_id,submitted_by,case_id,content) OUTPUT INSERTED.appeal_id VALUES(?,?,?,?,?)",matchId,team,v.id(),caseId,text(param(f,"content"),4000,true));entity="appeals";
                }
                case "decideAppeal" -> {
                    permitted(s.organizer());key=id(param(f,"appealId"));var a=one(c,"SELECT a.status,a.submitted_by FROM dbo.appeals a WITH(UPDLOCK,HOLDLOCK) JOIN dbo.matches m ON m.match_id=a.match_id WHERE a.appeal_id=? AND m.season_id=?",key,season);
                    require(num(a,"submitted_by")!=v.id(),"Không tự duyệt khiếu nại của mình.");String explanation=text(param(f,"decisionText"),4000,true);String decision=DisciplineRules.appeal(str(a,"status"),param(f,"decision"),explanation);
                    change(c,"UPDATE dbo.appeals SET status=?,decision_text=?,reviewed_by=? WHERE appeal_id=?",decision,explanation,v.id(),key);entity="appeals";
                    // A decision is recorded; changing scores or fines requires a separately audited correction.
                }
                default -> throw new IllegalArgumentException("Thao tác kỷ luật không hợp lệ.");
            }
            audit(c,v,"DISCIPLINE_"+action.toUpperCase(Locale.ROOT),entity,key,ip);return null;
        });
    }
}
