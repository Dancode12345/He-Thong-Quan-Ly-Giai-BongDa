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
    private static String columnsPresent(String table,String... columns){
        return "CASE WHEN "+java.util.Arrays.stream(columns)
            .map(column->"COL_LENGTH('"+table+"','"+column+"') IS NOT NULL")
            .collect(java.util.stream.Collectors.joining(" AND "))+" THEN 1 ELSE 0 END";
    }
    // Table and column names are fixed internal constants, never request input.
    private static final String PROFILE_CHECK=columnsPresent("dbo.seasons","competition_profile","venue_text","is_published","registration_online","is_demo");
    private static final String REVIEW_CHECK="CASE WHEN "+columnsPresent("dbo.match_reports","review_state","proposed_home","proposed_away","proposed_type","proposed_penalty_home","proposed_penalty_away","proposed_winner","result_reason","review_note")+"=1 AND "
        +columnsPresent("dbo.result_ban_served","case_id","match_id")+"=1 AND "
        +columnsPresent("dbo.result_event_state","event_id","previous_state")+"=1 THEN 1 ELSE 0 END";
    private static final String HEALTH_SQL="SELECT ("+CHECK_SQL+") AS table_count, "+PROFILE_CHECK+" AS profile_ok, "+REVIEW_CHECK+" AS review_ok";
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        try (Connection c=Database.open(); PreparedStatement ps=c.prepareStatement(HEALTH_SQL)) {
            ps.setQueryTimeout(5);
            int count;
            boolean profile, review;
            try(ResultSet rs=ps.executeQuery()){
                if(!rs.next())throw new SQLException("Missing health check result");
                count=rs.getInt("table_count");
                profile=rs.getInt("profile_ok")==1;
                review=rs.getInt("review_ok")==1;
            }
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
