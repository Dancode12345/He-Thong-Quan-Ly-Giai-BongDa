package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.goalazo.security.SessionAuth;
import vn.goalazo.security.Viewer;
import vn.goalazo.dao.teams.JdbcTeamDao;
import java.sql.SQLException;
import java.util.Set;
import vn.goalazo.model.teams.TeamsActor;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Shared parameter parsing, session actor resolution, and error forwarding for teams Servlets.
 */
final class TeamsRequestSupport {
    private TeamsRequestSupport() {}

    // Use only the Viewer refreshed by FoundationFilter. Resolve scope from the database.
    static TeamsActor resolveActor(HttpServletRequest req) throws SQLException {
        Viewer viewer=SessionAuth.current(req);
        if(viewer==null)throw new SecurityException("Yêu cầu đăng nhập.");
        JdbcTeamDao dao=new JdbcTeamDao();
        long season;
        if("/manage/teams".equals(req.getServletPath())){
            season=requirePositiveLong(req.getParameter("POST".equals(req.getMethod())?"seasonId":"season"),"mùa giải");
        }else{
            long teamId=requirePositiveLong(req.getParameter("teamId"),"đội bóng");
            season=dao.findById(teamId).orElseThrow(()->new IllegalArgumentException("Không tìm thấy đội bóng.")).getSeasonId();
        }
        var info=dao.findSeasonInfo(season).orElseThrow(()->new IllegalArgumentException("Không tìm thấy mùa giải."));
        long comp=info.getCompetitionId();
        if(viewer.isSuperAdmin())return new TeamsActor(viewer.id(),TeamsActor.ROLE_SUPER_ADMIN,null,null);
        for(String role:java.util.List.of("admin","secretary","coach","referee")){
            if(viewer.allows(comp,season,Set.of(role)))return new TeamsActor(viewer.id(),role,comp,season);
        }
        throw new SecurityException("Tài khoản không thuộc phạm vi mùa giải.");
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
