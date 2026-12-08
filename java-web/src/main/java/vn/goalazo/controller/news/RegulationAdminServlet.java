
package vn.goalazo.controller.news;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import vn.goalazo.dao.news.RegulationDao;
import vn.goalazo.model.news.Regulation;
import vn.goalazo.security.SessionAuth;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.news.RegulationService;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@WebServlet("/manage/regulations")
public final class RegulationAdminServlet extends HttpServlet {

    private static final Set<String> REGULATION_MANAGERS =
            Set.of("admin", "secretary");

    private final RegulationDao regulationDao = new RegulationDao();

    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        Viewer viewer = SessionAuth.current(req);

        if (viewer == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        try {
            String keyword = req.getParameter("keyword");
            List<Regulation> all = (keyword == null || keyword.isBlank())
                    ? regulationDao.findAll()
                    : regulationDao.searchByTitle(keyword.trim());

            List<Regulation> visible = all.stream()
                    .filter(item -> canManage(viewer, item.getSeasonId()))
                    .toList();

            req.setAttribute("regulationList", visible);
            req.setAttribute("keyword", keyword == null ? "" : keyword);

            String editId = req.getParameter("editId");
            if (editId != null && !editId.isBlank()) {
                long id = Long.parseLong(editId);
                Regulation item = regulationDao.findById(id);

                if (item == null
                        || !canManage(viewer, item.getSeasonId())) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }

                req.setAttribute("editRegulation", item);
            }

            req.getRequestDispatcher(
                    "/WEB-INF/views/news/regulations-manage.jsp")
                    .forward(req, resp);

        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
        } catch (SQLException e) {
            getServletContext().log(
                    "Cannot load regulation management page", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse resp)
            throws ServletException, IOException {

        req.setCharacterEncoding("UTF-8");

        Viewer viewer = SessionAuth.current(req);

        if (viewer == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String action = req.getParameter("action");

        try {
            if ("save".equals(action)) {
                saveRegulation(req, resp, viewer);
            } else if ("status".equals(action)) {
                updateStatus(req, resp, viewer);
            } else {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("regulationError", e.getMessage());
            resp.sendRedirect(req.getContextPath() + "/manage/regulations");
        } catch (SQLException e) {
            getServletContext().log(
                    "Cannot save regulation", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private void saveRegulation(
            HttpServletRequest req,
            HttpServletResponse resp,
            Viewer viewer)
            throws SQLException, IOException {

        Regulation item = new Regulation();

        String idValue = req.getParameter("regulationId");
        boolean editing = idValue != null && !idValue.isBlank();

        if (editing) {
            long id = Long.parseLong(idValue);
            Regulation old = regulationDao.findById(id);

            if (old == null
                    || !canManage(viewer, old.getSeasonId())) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            item.setRegulationId(id);
        }

        long seasonId = Long.parseLong(req.getParameter("seasonId"));

        if (!canManage(viewer, seasonId)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        item.setSeasonId(seasonId);
        item.setTitle(req.getParameter("title"));
        item.setContent(req.getParameter("content"));
        item.setAttachmentUrl(req.getParameter("attachmentUrl"));

        String versionValue = req.getParameter("version");
        item.setVersion(Integer.parseInt(versionValue));

        String effectiveValue = req.getParameter("effectiveAt");
        item.setEffectiveAt(
                effectiveValue == null || effectiveValue.isBlank()
                        ? null
                        : LocalDate.parse(effectiveValue));

        String status = req.getParameter("status");
        item.setStatus(status == null ? "draft" : status);
        item.setUpdatedBy(viewer.id());

        RegulationService.validate(item);

        if (editing) {
            regulationDao.update(item);
        } else {
            regulationDao.insert(item);
        }

        resp.sendRedirect(req.getContextPath() + "/manage/regulations");
    }

    private void updateStatus(
            HttpServletRequest req,
            HttpServletResponse resp,
            Viewer viewer)
            throws SQLException, IOException {

        long id = Long.parseLong(req.getParameter("regulationId"));
        String status = req.getParameter("status");

        Regulation item = regulationDao.findById(id);

        if (item == null
                || !canManage(viewer, item.getSeasonId())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        if (!Set.of("draft", "published", "hidden").contains(status)) {
            throw new IllegalArgumentException("Trạng thái không hợp lệ.");
        }

        regulationDao.updateStatus(id, status);

        resp.sendRedirect(req.getContextPath() + "/manage/regulations");
    }

    private boolean canManage(Viewer viewer, long seasonId) {
        if (viewer == null) {
            return false;
        }

        if (viewer.isSuperAdmin()) {
            return true;
        }

        try {
            Long competitionId =
                    regulationDao.findCompetitionIdBySeason(seasonId);

            return competitionId != null
                    && viewer.allows(
                            competitionId.longValue(),
                            seasonId,
                            REGULATION_MANAGERS);

        } catch (SQLException e) {
            getServletContext().log(
                    "Regulation permission check failed", e);
            return false;
        }
    }
}
