package vn.goalazo.controller.fixtures;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import vn.goalazo.model.fixtures.GroupItem;
import vn.goalazo.service.fixtures.GroupService;

@WebServlet(name = "ManageGroupsServlet", urlPatterns = {"/manage/fixtures/groups"})
public class ManageGroupsServlet extends HttpServlet {

    private final GroupService groupService = new GroupService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        long seasonId = parseLongOrDefault(req.getParameter("seasonId"), 1L);
        try {
            List<GroupItem> groups = groupService.listBySeason(seasonId);
            req.setAttribute("seasonId", seasonId);
            req.setAttribute("groups", groups);
            req.getRequestDispatcher("/WEB-INF/views/fixtures/groups.jsp").forward(req, resp);
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            throw new ServletException("Lỗi tải danh sách bảng đấu", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getParameter("action");
        long seasonId = parseLongOrDefault(req.getParameter("seasonId"), 1L);

        try {
            if ("create".equals(action)) {
                String code = req.getParameter("code");
                String name = req.getParameter("name");
                int sortOrder = parseIntOrDefault(req.getParameter("sortOrder"), 0);
                groupService.createGroup(seasonId, code, name, sortOrder);
                resp.sendRedirect(req.getContextPath() + "/manage/fixtures/groups?seasonId=" + seasonId + "&msg=created");
                return;
            }

            if ("update".equals(action)) {
                long groupId = parseLongOrDefault(req.getParameter("groupId"), 0L);
                String code = req.getParameter("code");
                String name = req.getParameter("name");
                int sortOrder = parseIntOrDefault(req.getParameter("sortOrder"), 0);
                boolean locked = "true".equalsIgnoreCase(req.getParameter("locked"))
                        || "on".equalsIgnoreCase(req.getParameter("locked"));
                groupService.updateGroup(seasonId, groupId, code, name, sortOrder, locked);
                resp.sendRedirect(req.getContextPath() + "/manage/fixtures/groups?seasonId=" + seasonId + "&msg=updated");
                return;
            }

            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Hành động không hợp lệ");
        } catch (IllegalArgumentException | IllegalStateException e) {
            req.setAttribute("error", e.getMessage());
            doGet(req, resp);
        } catch (SQLException e) {
            req.setAttribute("error", "Không lưu được dữ liệu. Kiểm tra mã bảng trùng hoặc ràng buộc dữ liệu.");
            doGet(req, resp);
        }
    }

    private long parseLongOrDefault(String raw, long defaultVal) {
        if (raw == null || raw.isBlank()) {
            return defaultVal;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private int parseIntOrDefault(String raw, int defaultVal) {
        if (raw == null || raw.isBlank()) {
            return defaultVal;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
