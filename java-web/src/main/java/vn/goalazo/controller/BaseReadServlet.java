package vn.goalazo.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import vn.goalazo.dao.ReadDao;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.service.SeasonSelection;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public abstract class BaseReadServlet extends HttpServlet {
    private final String title, description, sql;
    private final List<String> headers;
    private final boolean scoped;
    protected BaseReadServlet(String title, String description, List<String> headers, String sql, boolean scoped) {
        this.title=title; this.description=description; this.headers=headers; this.sql=sql; this.scoped=scoped;
    }
    @Override protected final void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("teamLogos", vn.goalazo.service.TeamLogos.BY_CODE);
        req.setAttribute("title", title);
        req.setAttribute("description", description);
        req.setAttribute("headers", headers);
        req.setAttribute("scoped", scoped);
        req.setAttribute("pagePath", req.getServletPath());
        try {
            List<SeasonOption> seasons = scoped ? new SeasonDao().findPublic() : List.of();
            Long selected = scoped ? SeasonSelection.select(req.getParameter("season"), seasons) : null;
            req.setAttribute("seasons", seasons);
            req.setAttribute("selectedSeason", selected);
            if(selected!=null) for(SeasonOption s:seasons) if(s.getId()==selected) req.setAttribute("seasonLabel",s.getLabel());
            req.setAttribute("rows", scoped && selected == null ? List.of() : new ReadDao().select(sql, selected));
            req.getRequestDispatcher("/WEB-INF/views/list.jsp").forward(req, resp);
        } catch (IllegalArgumentException e) {
            resp.setStatus(400);
            req.setAttribute("message", e.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
        } catch (SQLException e) {
            getServletContext().log("Read query failed; SQLState=" + e.getSQLState());
            resp.setStatus(503);
            req.setAttribute("message", "Chưa kết nối được SQL Server hoặc chưa khởi tạo schema. Kiểm tra cấu hình máy phát triển.");
            req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, resp);
        }
    }
}
