package vn.goalazo.controller;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.config.Database;
import java.io.IOException;
import java.sql.*;

@WebServlet("/api/health")
public final class HealthServlet extends HttpServlet {
    private static final int EXPECTED_TABLES=23;
    private static final String CHECK_SQL = """
        SELECT COUNT(*) FROM information_schema.tables
        WHERE TABLE_SCHEMA='dbo' AND TABLE_CATALOG=DB_NAME() AND table_type='BASE TABLE' AND table_name IN (
        'competitions','seasons','venues','users','user_roles','groups','teams','players','player_documents',
        'matches','match_lineups','match_officials','match_events','match_reports','disciplinary_cases','appeals',
        'team_finances','news','regulations','audit_logs','import_jobs','result_ban_served','result_event_state')
        """;
    private static boolean columnsPresent(Connection c,String table,String... columns)throws SQLException{
        if(columns.length==0)return true;
        String sql="SELECT "+String.join("+",java.util.Collections.nCopies(columns.length,"CASE WHEN COL_LENGTH(?,?) IS NULL THEN 0 ELSE 1 END"));
        try(PreparedStatement p=c.prepareStatement(sql)){
            p.setQueryTimeout(5);
            for(int i=0;i<columns.length;i++){p.setString(i*2+1,table);p.setString(i*2+2,columns[i]);}
            try(ResultSet r=p.executeQuery()){return r.next()&&r.getInt(1)==columns.length;}
        }
    }
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        try (Connection c=Database.open(); PreparedStatement ps=c.prepareStatement(CHECK_SQL)) {
            ps.setQueryTimeout(5);
            int count;
            try(ResultSet rs=ps.executeQuery()){count=rs.next()?rs.getInt(1):0;}
            boolean profile=columnsPresent(c,"dbo.seasons","competition_profile","venue_text","is_published","registration_online","is_demo");
            boolean review=columnsPresent(c,"dbo.match_reports","review_state","proposed_home","proposed_away","proposed_type","proposed_penalty_home","proposed_penalty_away","proposed_winner","result_reason","review_note")
                &&columnsPresent(c,"dbo.result_ban_served","case_id","match_id")
                &&columnsPresent(c,"dbo.result_event_state","event_id","previous_state");
            boolean ready=count==EXPECTED_TABLES&&profile&&review;
            resp.setStatus(ready?200:503);
            resp.getWriter().printf("{\"status\":\"%s\",\"database\":true,\"tables\":%d,\"expectedTables\":%d,\"competitionProfile\":%s,\"resultReview\":%s}",
                count!=EXPECTED_TABLES?"schema_incomplete":!ready?"schema_upgrade_required":"ok",count,EXPECTED_TABLES,profile,review);
        } catch (SQLException e) {
            getServletContext().log("Health check failed; SQLState=" + e.getSQLState());
            resp.setStatus(503);
            resp.getWriter().write("{\"status\":\"unavailable\",\"database\":false}");
        }
    }
}
