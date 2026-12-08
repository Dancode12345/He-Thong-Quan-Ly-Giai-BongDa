package vn.goalazo.controller.fixtures;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.KnockoutMatchDraft;
import vn.goalazo.service.fixtures.KnockoutMatchService;

@WebServlet(name = "ManageKnockoutServlet", urlPatterns = {"/manage/fixtures/knockout"})
public class ManageKnockoutServlet extends HttpServlet {

    private final KnockoutMatchService knockoutService = new KnockoutMatchService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), 1L);
        int bracketSize = parseBracketSizeOrDefault(req.getParameter("bracketSize"), 4);
        List<Long> selectedIds = parseSelectedIds(req.getParameterValues("teamId"));

        req.setAttribute("seasonId", seasonId);
        req.setAttribute("bracketSize", bracketSize);
        req.setAttribute("selectedIds", selectedIds);

        if (seasonId <= 0) {
            req.setAttribute("errorMessage", "seasonId không hợp lệ");
            req.setAttribute("approvedTeams", Collections.emptyList());
            req.setAttribute("previewMatches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/knockout.jsp").forward(req, resp);
            return;
        }

        try {
            List<GroupDrawTeam> approvedTeams = knockoutService.listApprovedTeams(seasonId);
            req.setAttribute("approvedTeams", approvedTeams);

            if (selectedIds.size() == bracketSize) {
                List<KnockoutMatchDraft> previewMatches = knockoutService.previewBracket(seasonId, selectedIds);
                req.setAttribute("previewMatches", previewMatches);
            } else {
                req.setAttribute("previewMatches", Collections.emptyList());
            }

            req.getRequestDispatcher("/WEB-INF/views/fixtures/knockout.jsp").forward(req, resp);
        } catch (Exception ex) {
            req.setAttribute("errorMessage", ex instanceof java.sql.SQLException ? "Không thể truy cập dữ liệu. Kiểm tra cấu hình SQL Server." : ex.getMessage());
            req.setAttribute("approvedTeams", Collections.emptyList());
            req.setAttribute("previewMatches", Collections.emptyList());
            req.getRequestDispatcher("/WEB-INF/views/fixtures/knockout.jsp").forward(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parsePositiveLongOrDefault(req.getParameter("seasonId"), -1L);
        int bracketSize = parseBracketSizeOrDefault(req.getParameter("bracketSize"), 4);
        List<Long> selectedIds = parseSelectedIds(req.getParameterValues("teamId"));

        if (seasonId <= 0) {
            redirectWithError(resp, req.getContextPath(), 1L, bracketSize, selectedIds, "seasonId không hợp lệ");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("save_bracket".equals(action)) {
                int saved = knockoutService.generateAndSaveBracket(seasonId, selectedIds);
                redirectWithMsg(resp, req.getContextPath(), seasonId, bracketSize, selectedIds,
                        "Đã sinh và lưu " + saved + " trận nhánh loại trực tiếp");
                return;
            }
            redirectWithError(resp, req.getContextPath(), seasonId, bracketSize, selectedIds, "Hành động không hỗ trợ");
        } catch (Exception ex) {
            String msg = ex instanceof java.sql.SQLException ? "Không lưu được dữ liệu. Kiểm tra ràng buộc hoặc dữ liệu trùng." : ex.getMessage() != null ? ex.getMessage() : "Lỗi khi sinh nhánh loại trực tiếp";
            redirectWithError(resp, req.getContextPath(), seasonId, bracketSize, selectedIds, msg);
        }
    }

    private List<Long> parseSelectedIds(String[] values) {
        if (values == null || values.length == 0) {
            return Collections.emptyList();
        }
        List<Long> result = new ArrayList<>();
        for (String raw : values) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                long id = Long.parseLong(raw.trim());
                if (id > 0) {
                    result.add(id);
                }
            } catch (NumberFormatException ignored) {
                // Bỏ qua giá trị không phải số
            }
        }
        return result;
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

    private int parseBracketSizeOrDefault(String raw, int defaultValue) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            int size = Integer.parseInt(raw.trim());
            return (size == 2 || size == 4 || size == 8) ? size : defaultValue;
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private void redirectWithMsg(
            HttpServletResponse resp, String contextPath, long seasonId, int bracketSize,
            List<Long> selectedIds, String msg) throws IOException {
        resp.sendRedirect(buildRedirectUrl(contextPath, seasonId, bracketSize, selectedIds, "msg", msg));
    }

    private void redirectWithError(
            HttpServletResponse resp, String contextPath, long seasonId, int bracketSize,
            List<Long> selectedIds, String error) throws IOException {
        resp.sendRedirect(buildRedirectUrl(contextPath, seasonId, bracketSize, selectedIds, "error", error));
    }

    private String buildRedirectUrl(
            String contextPath, long seasonId, int bracketSize,
            List<Long> selectedIds, String paramKey, String paramValue) {
        StringBuilder sb = new StringBuilder();
        sb.append(contextPath).append("/manage/fixtures/knockout?seasonId=").append(seasonId)
                .append("&bracketSize=").append(bracketSize);
        if (selectedIds != null) {
            for (Long id : selectedIds) {
                sb.append("&teamId=").append(id);
            }
        }
        sb.append("&").append(paramKey).append("=")
                .append(URLEncoder.encode(paramValue, StandardCharsets.UTF_8));
        return sb.toString();
    }
}
