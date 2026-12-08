package vn.goalazo.controller.fixtures;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import vn.goalazo.model.fixtures.MatchOfficialItem;
import vn.goalazo.model.fixtures.ScheduleMatchItem;
import vn.goalazo.service.fixtures.MatchOfficialService;
import vn.goalazo.service.fixtures.ScheduleMatchService;

@WebServlet(name = "ManageOfficialsServlet", urlPatterns = {"/manage/fixtures/officials"})
public class ManageOfficialsServlet extends HttpServlet {

    private final MatchOfficialService officialService = new MatchOfficialService();
    private final ScheduleMatchService scheduleService = new ScheduleMatchService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), 1L);
        req.setAttribute("seasonId", seasonId);

        if (seasonId <= 0) {
            req.setAttribute("errorMessage", "seasonId không hợp lệ");
            req.setAttribute("matches", Collections.emptyList());
            req.setAttribute("candidates", Collections.emptyMap());
            req.setAttribute("officials", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/officials.jsp").forward(req, resp);
            return;
        }

        try {
            List<ScheduleMatchItem> matches = scheduleService.listMatchesBySeason(seasonId);
            Map<Long, String> candidates = officialService.listCandidateOfficials();
            List<MatchOfficialItem> officials = officialService.listOfficialsBySeason(seasonId);

            req.setAttribute("matches", matches);
            req.setAttribute("candidates", candidates);
            req.setAttribute("officials", officials);
            req.getRequestDispatcher("/WEB-INF/views/fixtures/officials.jsp").forward(req, resp);
        } catch (Exception ex) {
            req.setAttribute("errorMessage", ex.getMessage());
            req.setAttribute("matches", Collections.emptyList());
            req.setAttribute("candidates", Collections.emptyMap());
            req.setAttribute("officials", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/officials.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), -1L);
        if (seasonId <= 0) {
            redirectWithError(resp, req.getContextPath(), 1L, "seasonId không hợp lệ");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("add_official_user".equals(action)) {
                String fullName = req.getParameter("fullName");
                long userId = officialService.createOrGetOfficialUserByName(seasonId, fullName);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã sẵn sàng trọng tài/cán bộ #" + userId + " (" + fullName.trim() + ")");
                return;
            }

            if ("assign".equals(action)) {
                long matchId = parsePositiveLongOrDefault(req.getParameter("matchId"), -1L);
                long userId = parsePositiveLongOrDefault(req.getParameter("userId"), -1L);
                String role = req.getParameter("officialRole");
                Long assignedBy = resolveSessionUserId(req);

                officialService.assignOfficial(seasonId, matchId, userId, role, assignedBy);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã phân công vai trò " + role + " cho người dùng #" + userId + " ở trận #" + matchId);
                return;
            }

            long matchOfficialId = parsePositiveLongOrDefault(req.getParameter("matchOfficialId"), -1L);
            if ("update_status".equals(action)) {
                String status = req.getParameter("status");
                officialService.updateOfficialStatus(matchOfficialId, status);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã cập nhật trạng thái phân công #" + matchOfficialId + " -> " + status);
                return;
            }

            if ("remove".equals(action)) {
                officialService.removeOfficial(matchOfficialId);
                redirectWithMsg(resp, req.getContextPath(), seasonId,
                        "Đã gỡ phân công #" + matchOfficialId);
                return;
            }

            redirectWithError(resp, req.getContextPath(), seasonId, "Hành động không hỗ trợ");
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : "Lỗi khi phân công trọng tài";
            redirectWithError(resp, req.getContextPath(), seasonId, msg);
        }
    }

    private Long resolveSessionUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        for (String key : List.of("userId", "currentUserId", "authUserId")) {
            Object val = session.getAttribute(key);
            if (val instanceof Long l && l > 0) {
                return l;
            }
            if (val instanceof Integer i && i > 0) {
                return i.longValue();
            }
        }
        return null;
    }

    private long parsePositiveLongOrDefault(String raw, long defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return -1L;
        }
    }

    private void redirectWithMsg(HttpServletResponse resp, String contextPath, long seasonId, String msg)
            throws IOException {
        String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/officials?seasonId=" + seasonId + "&msg=" + encoded);
    }

    private void redirectWithError(HttpServletResponse resp, String contextPath, long seasonId, String error)
            throws IOException {
        String encoded = URLEncoder.encode(error, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/officials?seasonId=" + seasonId + "&error=" + encoded);
    }
}