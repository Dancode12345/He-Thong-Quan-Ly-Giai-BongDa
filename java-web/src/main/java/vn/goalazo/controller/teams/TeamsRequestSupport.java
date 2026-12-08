package vn.goalazo.controller.teams;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.dao.teams.*;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.model.teams.*;
import vn.goalazo.security.*;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

final class TeamsRequestSupport {
    private TeamsRequestSupport(){}
    static Viewer viewer(HttpServletRequest r){
        Viewer v=SessionAuth.current(r);if(v==null)throw new SecurityException("Yêu cầu đăng nhập.");return v;
    }
    static SeasonRegistrationInfo season(long id)throws SQLException{
        return new JdbcTeamDao().findSeasonInfo(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy mùa giải."));
    }
    static Team team(long id)throws SQLException{
        return new JdbcTeamDao().findById(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy đội bóng."));
    }
    static Team team(long id,long sid)throws SQLException{
        Team t=team(id);if(t.getSeasonId()!=sid)throw new SecurityException("Đội không thuộc mùa giải.");return t;
    }
    static long player(long id,long tid)throws SQLException{
        Player p=new JdbcPlayerDao().findById(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy cầu thủ."));
        if(p.getTeamId()!=tid)throw new SecurityException("Cầu thủ không thuộc đội.");return id;
    }
    static long document(long id,long tid)throws SQLException{
        PlayerDocument d=new JdbcPlayerDocumentDao().findById(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy giấy tờ."));
        player(d.getPlayerId(),tid);return id;
    }
    static MatchContext match(long mid,long tid)throws SQLException{
        MatchContext m=new JdbcMatchLineupDao().findMatchContext(mid).orElseThrow(()->new IllegalArgumentException("Không tìm thấy trận."));
        if(!m.includesTeam(tid)||team(tid).getSeasonId()!=m.getSeasonId())throw new SecurityException("Đội không thuộc trận.");
        return m;
    }
    static TeamsActor actor(Viewer v,long sid,String... roles)throws SQLException{
        SeasonRegistrationInfo s=season(sid);
        for(String role:roles)if(v.allows(s.getCompetitionId(),sid,Set.of(role)))
            return new TeamsActor(v.id(),v.isSuperAdmin()?"super_admin":role,s.getCompetitionId(),sid);
        throw new SecurityException("Không có quyền trong mùa giải này.");
    }
    static TeamsActor manager(Viewer v,long sid)throws SQLException{return actor(v,sid,"admin","secretary","coach");}
    static TeamsActor lineupActor(Viewer v,MatchContext match,Team team,boolean approve)throws SQLException{
        long sid=match.getSeasonId();SeasonRegistrationInfo s=season(sid);
        if(v.allows(s.getCompetitionId(),sid,Set.of("admin","secretary")))return actor(v,sid,"admin","secretary");
        if(!approve&&team.getCoachUserId()!=null&&team.getCoachUserId()==v.id()&&v.allows(s.getCompetitionId(),sid,Set.of("coach")))return actor(v,sid,"coach");
        if(match.isRefereeAssigned(v.id())&&v.allows(s.getCompetitionId(),sid,Set.of("referee"))){
            if(approve&&team.getCoachUserId()!=null&&team.getCoachUserId()==v.id())throw new SecurityException("Không tự duyệt đội hình đội mình.");
            return actor(v,sid,"referee");
        }
        throw new SecurityException("Không có quyền đối với đội hình trận.");
    }
    static List<SeasonOption> available(Viewer v)throws SQLException{
        try(var lease=TeamsJdbc.open();var p=lease.connection().prepareStatement("SELECT s.season_id,s.competition_id,CONCAT(c.name,N' — ',s.name) FROM dbo.seasons s JOIN dbo.competitions c ON c.competition_id=s.competition_id ORDER BY s.start_date DESC,s.season_id DESC");var r=p.executeQuery()){
            List<SeasonOption> list=new ArrayList<>();while(r.next())if(v.allows(r.getLong(2),r.getLong(1),Set.of("admin","secretary","coach","referee")))list.add(new SeasonOption(r.getLong(1),r.getString(3)));return list;
        }
    }
    static List<Map<String,Object>> matchLinks(Viewer v,SeasonRegistrationInfo s)throws SQLException{
        String sql="""
            SELECT m.match_id,t.team_id,t.team_name,h.name AS home_name,a.name AS away_name,m.status
            FROM dbo.matches m JOIN dbo.teams h ON h.team_id=m.home_team_id AND h.status='approved'
            JOIN dbo.teams a ON a.team_id=m.away_team_id AND a.status='approved'
            CROSS APPLY (VALUES(h.team_id,h.name,h.coach_user_id),(a.team_id,a.name,a.coach_user_id)) t(team_id,team_name,coach_user_id)
            WHERE m.season_id=? AND (?=1 OR (?=1 AND t.coach_user_id=?) OR (?=1 AND EXISTS(
            SELECT 1 FROM dbo.match_officials o WHERE o.match_id=m.match_id AND o.user_id=? AND o.official_role IN ('referee','supervisor') AND o.status IN ('assigned','confirmed'))))
            ORDER BY m.round_number,m.match_id,t.team_id
            """;
        return query(sql,s.getSeasonId(),v.allows(s.getCompetitionId(),s.getSeasonId(),Set.of("admin","secretary"))?1:0,
            v.allows(s.getCompetitionId(),s.getSeasonId(),Set.of("coach"))?1:0,v.id(),v.allows(s.getCompetitionId(),s.getSeasonId(),Set.of("referee"))?1:0,v.id());
    }
    static List<Map<String,Object>> coachOptions(SeasonRegistrationInfo s)throws SQLException{
        return query("SELECT DISTINCT u.user_id,u.username,COALESCE(u.full_name,u.username) AS full_name FROM dbo.users u JOIN dbo.user_roles r ON r.user_id=u.user_id WHERE u.is_active=1 AND r.role='coach' AND r.competition_id=? AND (r.season_id IS NULL OR r.season_id=?) ORDER BY u.username",s.getCompetitionId(),s.getSeasonId());
    }
    static List<Map<String,Object>> query(String sql,Object... args)throws SQLException{
        try(var lease=TeamsJdbc.open();var p=lease.connection().prepareStatement(sql)){
            p.setQueryTimeout(15);for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            try(var r=p.executeQuery()){List<Map<String,Object>> list=new ArrayList<>();while(r.next()){
                Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=r.getMetaData().getColumnCount();i++)row.put(r.getMetaData().getColumnLabel(i).toLowerCase(Locale.ROOT),r.getObject(i));list.add(row);
            }return list;}
        }
    }
    static void assignCoach(long tid,long sid,long uid)throws SQLException{
        SeasonRegistrationInfo s=season(sid);
        if(!s.isRosterEditable())throw new IllegalStateException("Hồ sơ đã khóa.");
        if(coachOptions(s).stream().noneMatch(x->((Number)x.get("user_id")).longValue()==uid))throw new IllegalArgumentException("Tài khoản chưa có quyền HLV tại giải này.");
        try(var lease=TeamsJdbc.open();var p=lease.connection().prepareStatement("UPDATE dbo.teams SET coach_user_id=? WHERE team_id=? AND season_id=?")){
            p.setLong(1,uid);p.setLong(2,tid);p.setLong(3,sid);if(p.executeUpdate()!=1)throw new IllegalArgumentException("Không tìm thấy đội.");
        }
    }
    static void checkSuspensions(long mid,long tid)throws SQLException{
        if(!query("""
            SELECT TOP 1 l.player_id FROM dbo.match_lineups l JOIN dbo.matches m ON m.match_id=l.match_id
            JOIN dbo.disciplinary_cases d ON d.season_id=m.season_id AND d.player_id=l.player_id AND d.team_id=l.team_id
            WHERE l.match_id=? AND l.team_id=? AND d.status='decided' AND d.served_matches<d.ban_matches
            AND (d.effective_from IS NULL OR d.effective_from<=COALESCE(m.scheduled_at,SYSDATETIME()))
            """,mid,tid).isEmpty())throw new IllegalStateException("Đội hình có cầu thủ đang chịu án treo giò.");
    }
    @FunctionalInterface interface Write {long run(Viewer v)throws SQLException;}
    static void write(HttpServletRequest req,long sid,String action,String entity,Write work)throws SQLException{
        Viewer old=viewer(req);
        if(!SessionAuth.valid(req))throw new SecurityException("CSRF không hợp lệ.");
        try(Connection c=Database.open()){
            c.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);c.setAutoCommit(false);
            try{
                Viewer fresh=AuthDao.refresh(c,old);if(fresh==null)throw new SecurityException("Phiên đăng nhập hết hiệu lực.");
                try(var p=c.prepareStatement("SELECT season_id FROM dbo.seasons WITH(UPDLOCK,HOLDLOCK) WHERE season_id=?")){
                    p.setLong(1,sid);try(var r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Không tìm thấy mùa giải.");}
                }
                long key=TeamsJdbc.join(c,()->work.run(fresh));
                AuthDao.audit(c,fresh.id(),"TEAMS_"+action.toUpperCase(Locale.ROOT),entity,key,req.getRemoteAddr());c.commit();
            }catch(SQLException|RuntimeException e){c.rollback();throw e;}
        }
    }
    static void redirect(HttpServletRequest req,HttpServletResponse res,String path){
        res.setStatus(303);res.setHeader("Location",req.getContextPath()+path);
    }
    static void fail(HttpServletRequest req,HttpServletResponse res,Exception e)throws ServletException,IOException{
        if(e instanceof SecurityException){forwardError(req,res,403,e.getMessage());}
        else if(e instanceof IllegalStateException){forwardError(req,res,409,e.getMessage());}
        else if(e instanceof IllegalArgumentException){forwardError(req,res,400,e.getMessage());}
        else {req.getServletContext().log("Teams failed; SQLState="+((SQLException)e).getSQLState());forwardError(req,res,409,"Không thể xử lý dữ liệu. Kiểm tra ràng buộc và kết nối SQL Server.");}
    }
    static long requirePositiveLong(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Thiếu tham số " + label + ".");
        }
        try {
            long value = Long.parseLong(raw.trim());
            if (value <= 0) {
                throw new IllegalArgumentException(label + " phải lớn hơn 0.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " không hợp lệ.");
        }
    }

    static Integer optionalInt(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " phải là số nguyên.");
        }
    }

    static LocalDate optionalDate(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " phải đúng định dạng YYYY-MM-DD.");
        }
    }

    static void forwardError(HttpServletRequest req, HttpServletResponse resp, int status, String message)
            throws ServletException, IOException {
        resp.setStatus(status);
        req.setAttribute("title", "Thông báo");
        req.setAttribute("message", message);
        req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
    }
}
