
package vn.goalazo.controller.news;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import vn.goalazo.dao.news.NewsDao;
import vn.goalazo.model.news.News;
import vn.goalazo.security.SessionAuth;
import vn.goalazo.security.Viewer;
import vn.goalazo.service.news.NewsService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

@WebServlet("/manage/content")
public final class NewsAdminServlet extends HttpServlet {

    private static final Set<String> NEWS_MANAGERS =
            Set.of("admin", "secretary");

    private final NewsDao newsDao = new NewsDao();

    // Kiểm tra quyền quản lý tin tức theo mùa giải.
    private boolean canManageNews(Viewer viewer, Long seasonId) {
        if (viewer == null) {
            return false;
        }

        // Quản trị viên cấp cao được quản lý toàn bộ tin tức.
        if (viewer.isSuperAdmin()) {
            return true;
        }

        // Tin không thuộc mùa giải chỉ dành cho super_admin.
        if (seasonId == null || seasonId <= 0) {
            return false;
        }

        try {
            Long competitionId =
                    newsDao.findCompetitionIdBySeason(seasonId);

            return competitionId != null
                && viewer.allows(
                    competitionId.longValue(),
                    seasonId,
                    NEWS_MANAGERS
                );

        } catch (SQLException e) {
            getServletContext().log(
                    "News permission check failed; SQLState="
                    + e.getSQLState()
            );
            return false;
        }
    }

    @Override
    protected void doGet(
            HttpServletRequest req,
            HttpServletResponse resp
    ) throws ServletException, IOException {

        Viewer viewer = SessionAuth.current(req);

        if (viewer == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try {
            String keyword = req.getParameter("keyword");

            List<News> newsList;

            if (keyword != null && !keyword.trim().isEmpty()) {
                newsList = newsDao.searchByTitle(keyword);
            } else {
                newsList = newsDao.findAll();
            }

            req.setAttribute("newsList", newsList);
            req.setAttribute("keyword", keyword);

            // Lấy bài viết cần chỉnh sửa nếu có ID.
            String editId = req.getParameter("editId");

            if (editId != null && !editId.isBlank()) {
                long id = Long.parseLong(editId);
                News editNews = newsDao.findById(id);

                if (editNews == null) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }

                if (!canManageNews(viewer, editNews.getSeasonId())) {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }

                req.setAttribute("editNews", editNews);
            }

            req.getRequestDispatcher(
                    "/WEB-INF/views/news/manage.jsp"
            ).forward(req, resp);

        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);

        } catch (SQLException e) {
            getServletContext().log(
                    "News management query failed; SQLState="
                    + e.getSQLState()
            );
            resp.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE
            );
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse resp
    ) throws ServletException, IOException {

        Viewer viewer = SessionAuth.current(req);

        if (viewer == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        req.setCharacterEncoding("UTF-8");

        String action = req.getParameter("action");

        try {
            if ("save".equals(action)) {
                saveNews(req, resp, viewer);
                return;
            }

            if ("status".equals(action)) {
                updateStatus(req, resp, viewer);
                return;
            }

            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);

        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST);

        } catch (SQLException e) {
            getServletContext().log(
                    "News management update failed; SQLState="
                    + e.getSQLState()
            );
            resp.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE
            );
        }
    }

    // Thêm mới hoặc cập nhật tin tức.
    private void saveNews(
            HttpServletRequest req,
            HttpServletResponse resp,
            Viewer viewer
    ) throws SQLException, IOException {

        News news = new News();

        String id = req.getParameter("newsId");

        if (id != null && !id.isBlank()) {
            news.setNewsId(Long.parseLong(id));

            News oldNews = newsDao.findById(news.getNewsId());

            if (oldNews == null) {
                throw new IllegalArgumentException(
                        "Không tìm thấy tin tức."
                );
            }

            if (!canManageNews(viewer, oldNews.getSeasonId())) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        }

        news.setTitle(req.getParameter("title"));
        news.setCategory(req.getParameter("category"));
        news.setContent(req.getParameter("content"));
        news.setImageUrl(req.getParameter("imageUrl"));
        news.setStatus(req.getParameter("status"));
        news.setSeasonId(
                parseNullableLong(req.getParameter("seasonId"))
        );

        // Kiểm tra quyền đối với mùa giải được chọn.
        if (!canManageNews(viewer, news.getSeasonId())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // authorId để NULL nếu chưa tích hợp thông tin người dùng.
        news.setAuthorId(null);

        NewsService.validate(news);

        if (news.getNewsId() > 0) {
            newsDao.update(news);
        } else {
            newsDao.insert(news);
        }

        resp.sendRedirect(
                req.getContextPath() + "/manage/content"
        );
    }

    // Thay đổi trạng thái bài viết.
    private void updateStatus(
            HttpServletRequest req,
            HttpServletResponse resp,
            Viewer viewer
    ) throws SQLException, IOException {

        long id = Long.parseLong(req.getParameter("newsId"));
        String status = req.getParameter("status");

        if (!List.of("draft", "published", "hidden").contains(status)) {
            throw new IllegalArgumentException(
                    "Trạng thái không hợp lệ."
            );
        }

        News news = newsDao.findById(id);

        if (news == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        if (!canManageNews(viewer, news.getSeasonId())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        newsDao.updateStatus(id, status);

        resp.sendRedirect(
                req.getContextPath() + "/manage/content"
        );
    }

    // Chuyển seasonId rỗng thành NULL.
    private Long parseNullableLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        long result = Long.parseLong(value);

        if (result <= 0) {
            throw new IllegalArgumentException(
                    "ID mùa giải không hợp lệ."
            );
        }

        return result;
    }
}
