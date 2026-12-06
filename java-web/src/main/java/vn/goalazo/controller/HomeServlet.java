package vn.goalazo.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.home.HomeDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.TeamLogos;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/home")
public final class HomeServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pagePath","/home");
        req.setAttribute("title","Trang chủ");
        req.setAttribute("scoped",true);
        req.setAttribute("teamLogos",TeamLogos.BY_CODE);
        try {
            List<SeasonOption> seasons=new SeasonDao().findPublic();
            Long selected=SeasonSelection.select(req.getParameter("season"),seasons);
            req.setAttribute("seasons",seasons);
            req.setAttribute("selectedSeason",selected);
            if (selected!=null) {
                for (SeasonOption s:seasons) if(s.getId()==selected) req.setAttribute("seasonLabel",s.getLabel());
                HomeDao dao=new HomeDao();
                var featured=dao.featured(selected);
                if(!featured.isEmpty()) req.setAttribute("featured",featured.get(0));
                req.setAttribute("homeNews",dao.news(selected));
                req.setAttribute("groupStandings",dao.standings(selected));
            }
        } catch (IllegalArgumentException e) {
            resp.setStatus(400); req.setAttribute("message",e.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req,resp); return;
        } catch (SQLException e) {
            getServletContext().log("Home data unavailable; SQLState="+e.getSQLState());
            req.setAttribute("dataUnavailable",true);
        }
        req.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(req,resp);
    }
}
