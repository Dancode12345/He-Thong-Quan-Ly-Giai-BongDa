package vn.goalazo.controller;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.config.Database;
import java.io.IOException;
import java.sql.*;

@WebServlet("/api/health")
public final class HealthServlet extends HttpServlet {
    private static final String CHECK_SQL = """
        SELECT COUNT(*) FROM information_schema.tables
        WHERE TABLE_SCHEMA='dbo' AND TABLE_CATALOG=DB_NAME() AND table_type='BASE TABLE' AND table_name IN (
        'competitions','seasons','venues','users','user_roles','groups','teams','players','player_documents',
        'matches','match_lineups','match_officials','match_events','match_reports','disciplinary_cases','appeals',
        'team_finances','news','regulations','audit_logs','import_jobs')
        """;
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        try (Connection c=Database.open(); PreparedStatement ps=c.prepareStatement(CHECK_SQL)) {
            ps.setQueryTimeout(5);
            try (ResultSet rs=ps.executeQuery()) {
                int count=rs.next()?rs.getInt(1):0;
                resp.setStatus(count==21?200:503);
                resp.getWriter().printf("{\"status\":\"%s\",\"database\":true,\"tables\":%d,\"expectedTables\":21}",count==21?"ok":"schema_incomplete",count);
            }
        } catch (SQLException e) {
            getServletContext().log("Health check failed; SQLState=" + e.getSQLState());
            resp.setStatus(503);
            resp.getWriter().write("{\"status\":\"unavailable\",\"database\":false}");
        }
    }
}
