package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import vn.goalazo.model.teams.TeamsActor;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Shared parameter parsing, session actor resolution, and error forwarding for teams Servlets.
 */
final class TeamsRequestSupport {
    static final String SESSION_ACTOR_ATTR = "auth.teamsActor";
    static final String SESSION_USER_ID = "auth.userId";
    static final String SESSION_ROLE = "auth.role";
    static final String SESSION_COMPETITION_ID = "auth.competitionId";
    static final String SESSION_SEASON_ID = "auth.seasonId";

    private TeamsRequestSupport() {}

    static TeamsActor resolveActor(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object direct = session.getAttribute(SESSION_ACTOR_ATTR);
        if (direct instanceof TeamsActor actor) {
            return actor;
        }
        Object userIdObj = session.getAttribute(SESSION_USER_ID);
        Object roleObj = session.getAttribute(SESSION_ROLE);
        if (userIdObj instanceof Number n && roleObj instanceof String role && !role.isBlank()) {
            Long compId = session.getAttribute(SESSION_COMPETITION_ID) instanceof Number c ? c.longValue() : null;
            Long seasonId = session.getAttribute(SESSION_SEASON_ID) instanceof Number s ? s.longValue() : null;
            return new TeamsActor(n.longValue(), role, compId, seasonId);
        }
        return null;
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
