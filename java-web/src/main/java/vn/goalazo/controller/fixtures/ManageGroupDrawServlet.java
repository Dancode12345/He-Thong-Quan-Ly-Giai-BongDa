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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.GroupItem;
import vn.goalazo.service.fixtures.GroupDrawService;
import vn.goalazo.service.fixtures.GroupService;

@WebServlet(name = "ManageGroupDrawServlet", urlPatterns = {"/manage/fixtures/draw"})
public class ManageGroupDrawServlet extends HttpServlet {

    private final GroupService groupService = new GroupService();
    private final GroupDrawService groupDrawService = new GroupDrawService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), 1L);
        int potCount = parsePotCountOrDefault(req.getParameter("potCount"), 1);
        req.setAttribute("selectedPotCount", potCount);

        if (seasonId <= 0) {
            req.setAttribute("errorMessage", "seasonId không hợp lệ");
            req.setAttribute("seasonId", 1L);
            req.getRequestDispatcher("/WEB-INF/views/fixtures/draw.jsp").forward(req, resp);
            return;
        }

        try {
            Map<Long, Integer> customPots = getSessionCustomPots(req.getSession(false), seasonId);
            List<GroupItem> groups = groupService.listBySeason(seasonId);
            List<GroupDrawTeam> teams = groupDrawService.listApprovedTeamsWithPots(seasonId, potCount, customPots);
            req.setAttribute("seasonId", seasonId);
            req.setAttribute("groups", groups);
            req.setAttribute("teams", teams);
            req.getRequestDispatcher("/WEB-INF/views/fixtures/draw.jsp").forward(req, resp);
        } catch (Exception ex) {
            req.setAttribute("seasonId", seasonId);
            req.setAttribute("errorMessage", ex instanceof java.sql.SQLException ? "Không thể truy cập dữ liệu. Kiểm tra cấu hình SQL Server." : ex.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/draw.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), -1L);
        int potCount = parsePotCountOrDefault(req.getParameter("potCount"), 1);
        if (seasonId <= 0) {
            redirectWithError(resp, req.getContextPath(), 1L, potCount, "seasonId không hợp lệ");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("reset_pots".equals(action)) {
                HttpSession session = req.getSession(false);
                if (session != null) {
                    session.removeAttribute(potSessionKey(seasonId));
                }
                redirectWithMsg(resp, req.getContextPath(), seasonId, potCount,
                        "Đã đặt lại hạt giống theo chia đều tự động");
                return;
            }
            if ("auto_draw".equals(action)) {
                Map<Long, Integer> customPots = extractTeamPots(req);
                if (!customPots.isEmpty()) {
                    req.getSession(true).setAttribute(potSessionKey(seasonId), customPots);
                }
                int count = groupDrawService.drawGroupsAutomatically(seasonId, potCount, customPots);
                redirectWithMsg(resp, req.getContextPath(), seasonId, potCount,
                        "Đã bốc thăm " + count + " đội theo hạt giống");
                return;
            }
            if ("manual_assign".equals(action)) {
                Map<Long, Integer> customPots = extractTeamPots(req);
                if (!customPots.isEmpty()) {
                    req.getSession(true).setAttribute(potSessionKey(seasonId), customPots);
                }
                Map<Long, Long> assignments = extractManualAssignments(req);
                int count = groupDrawService.assignGroupsManually(seasonId, assignments);
                redirectWithMsg(resp, req.getContextPath(), seasonId, potCount,
                        "Đã lưu phân bảng thủ công cho " + count + " đội");
                return;
            }
            redirectWithError(resp, req.getContextPath(), seasonId, potCount, "Hành động không hỗ trợ");
        } catch (Exception ex) {
            String msg = ex instanceof java.sql.SQLException ? "Không lưu được dữ liệu. Kiểm tra ràng buộc hoặc dữ liệu trùng." : ex.getMessage() != null ? ex.getMessage() : "Có lỗi xảy ra khi xử lý phân bảng";
            redirectWithError(resp, req.getContextPath(), seasonId, potCount, msg);
        }
    }

    private String potSessionKey(long seasonId) {
        return "MOD0402_CUSTOM_POTS_SEASON_" + seasonId;
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getSessionCustomPots(HttpSession session, long seasonId) {
        if (session == null) {
            return null;
        }
        Object raw = session.getAttribute(potSessionKey(seasonId));
        if (raw instanceof Map<?, ?> map) {
            Map<Long, Integer> result = new HashMap<>();
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (e.getKey() instanceof Long k && e.getValue() instanceof Integer v) {
                    result.put(k, v);
                }
            }
            return result;
        }
        return null;
    }

    private Map<Long, Integer> extractTeamPots(HttpServletRequest req) {
        Map<Long, Integer> map = new HashMap<>();
        for (Map.Entry<String, String[]> entry : req.getParameterMap().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith("pot_")) {
                continue;
            }
            String teamIdStr = key.substring("pot_".length());
            try {
                long teamId = Long.parseLong(teamIdStr);
                String rawVal = entry.getValue() != null && entry.getValue().length > 0 ? entry.getValue()[0].trim() : "1";
                int pot = Integer.parseInt(rawVal);
                if (pot >= 1 && pot <= 4) {
                    map.put(teamId, pot);
                }
            } catch (NumberFormatException ignored) {
                // Bỏ qua giá trị pot không hợp lệ
            }
        }
        return map;
    }

    private Map<Long, Long> extractManualAssignments(HttpServletRequest req) {
        Map<Long, Long> map = new HashMap<>();
        for (Map.Entry<String, String[]> entry : req.getParameterMap().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith("group_")) {
                continue;
            }
            String teamIdStr = key.substring("group_".length());
            try {
                long teamId = Long.parseLong(teamIdStr);
                String rawVal = entry.getValue() != null && entry.getValue().length > 0 ? entry.getValue()[0].trim() : "";
                if (rawVal.isEmpty()) {
                    map.put(teamId, null);
                } else {
                    map.put(teamId, Long.parseLong(rawVal));
                }
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Giá trị bảng đấu không hợp lệ");
            }
        }
        return map;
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

    private int parsePotCountOrDefault(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return (val >= 1 && val <= 4) ? val : defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private void redirectWithMsg(HttpServletResponse resp, String contextPath, long seasonId, int potCount, String msg)
            throws IOException {
        String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/draw?seasonId=" + seasonId
                + "&potCount=" + potCount + "&msg=" + encoded);
    }

    private void redirectWithError(HttpServletResponse resp, String contextPath, long seasonId, int potCount, String error)
            throws IOException {
        String encoded = URLEncoder.encode(error, StandardCharsets.UTF_8);
        resp.sendRedirect(contextPath + "/manage/fixtures/draw?seasonId=" + seasonId
                + "&potCount=" + potCount + "&error=" + encoded);
    }
}
