package vn.goalazo.controller.fixtures;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.GroupItem;
import vn.goalazo.model.fixtures.RoundRobinMatchDraft;
import vn.goalazo.service.fixtures.RoundRobinMatchService;

@WebServlet(name = "ManageRoundRobinServlet", urlPatterns = {"/manage/fixtures/roundrobin"})
public class ManageRoundRobinServlet extends HttpServlet {

    private final RoundRobinMatchService matchService = new RoundRobinMatchService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), 1L);
        Long groupId;
        try { groupId = parseOptionalPositiveLong(req.getParameter("groupId")); }
        catch (IllegalArgumentException ex) { resp.sendError(400, ex.getMessage()); return; }
        boolean doubleRoundRobin = "true".equalsIgnoreCase(req.getParameter("doubleRoundRobin"))
                || "1".equals(req.getParameter("doubleRoundRobin"));

        req.setAttribute("seasonId", seasonId);
        req.setAttribute("selectedGroupId", groupId);
        req.setAttribute("doubleRoundRobin", doubleRoundRobin);

        if (seasonId <= 0) {
            req.setAttribute("errorMessage", "seasonId không hợp lệ");
            req.setAttribute("groups", Collections.emptyList());
            req.setAttribute("teams", Collections.emptyList());
            req.setAttribute("previewMatches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/roundrobin.jsp").forward(req, resp);
            return;
        }

        try {
            List<GroupItem> groups = matchService.listGroupsBySeason(seasonId);
            List<GroupDrawTeam> teams = matchService.listEligibleTeams(seasonId, groupId);
            req.setAttribute("groups", groups);
            req.setAttribute("teams", teams);

            if (teams.size() >= 2) {
                List<RoundRobinMatchDraft> previewMatches = matchService.previewSchedule(seasonId, groupId, doubleRoundRobin);
                req.setAttribute("previewMatches", previewMatches);
            } else {
                req.setAttribute("previewMatches", Collections.emptyList());
            }

            req.getRequestDispatcher("/WEB-INF/views/fixtures/roundrobin.jsp").forward(req, resp);
        } catch (Exception ex) {
            req.setAttribute("errorMessage", ex instanceof java.sql.SQLException ? "Không thể truy cập dữ liệu. Kiểm tra cấu hình SQL Server." : ex.getMessage());
            req.setAttribute("groups", Collections.emptyList());
            req.setAttribute("teams", Collections.emptyList());
            req.setAttribute("previewMatches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/roundrobin.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), -1L);
        Long groupId;
        try { groupId = parseOptionalPositiveLong(req.getParameter("groupId")); }
        catch (IllegalArgumentException ex) { resp.sendError(400, ex.getMessage()); return; }
        boolean doubleRoundRobin = "true".equalsIgnoreCase(req.getParameter("doubleRoundRobin"))
                || "1".equals(req.getParameter("doubleRoundRobin"))
                || "on".equalsIgnoreCase(req.getParameter("doubleRoundRobin"));

        if (seasonId <= 0) {
            redirectWithError(resp, req.getContextPath(), 1L, groupId, doubleRoundRobin, "seasonId không hợp lệ");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("save_schedule".equals(action)) {
                int savedCount = matchService.generateAndSaveMatches(seasonId, groupId, doubleRoundRobin);
                redirectWithMsg(resp, req.getContextPath(), seasonId, groupId, doubleRoundRobin,
                        "Đã sinh và lưu " + savedCount + " trận đấu vòng tròn");
                return;
            }
            redirectWithError(resp, req.getContextPath(), seasonId, groupId, doubleRoundRobin, "Hành động không hỗ trợ");
        } catch (Exception ex) {
            String msg = ex instanceof java.sql.SQLException ? "Không lưu được dữ liệu. Kiểm tra ràng buộc hoặc dữ liệu trùng." : ex.getMessage() != null ? ex.getMessage() : "Có lỗi xảy ra khi sinh lịch vòng tròn";
            redirectWithError(resp, req.getContextPath(), seasonId, groupId, doubleRoundRobin, msg);
        }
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

    private Long parseOptionalPositiveLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw.trim());
            if (val <= 0) throw new IllegalArgumentException("ID bảng đấu không hợp lệ");
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("ID bảng đấu không hợp lệ");
        }
    }

    private void redirectWithMsg(
            HttpServletResponse resp, String contextPath, long seasonId, Long groupId,
            boolean doubleRoundRobin, String msg) throws IOException {
        String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8);
        String url = contextPath + "/manage/fixtures/roundrobin?seasonId=" + seasonId
                + (groupId != null ? "&groupId=" + groupId : "")
                + "&doubleRoundRobin=" + doubleRoundRobin
                + "&msg=" + encoded;
        resp.sendRedirect(url);
    }

    private void redirectWithError(
            HttpServletResponse resp, String contextPath, long seasonId, Long groupId,
            boolean doubleRoundRobin, String error) throws IOException {
        String encoded = URLEncoder.encode(error, StandardCharsets.UTF_8);
        String url = contextPath + "/manage/fixtures/roundrobin?seasonId=" + seasonId
                + (groupId != null ? "&groupId=" + groupId : "")
                + "&doubleRoundRobin=" + doubleRoundRobin
                + "&error=" + encoded;
        resp.sendRedirect(url);
    }
}
