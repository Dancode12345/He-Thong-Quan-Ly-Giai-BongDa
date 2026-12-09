package vn.goalazo.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.home.HomeDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.PublicDataCache;
import java.util.Map;
import vn.goalazo.service.TeamLogos;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

@WebServlet("/home")
public final class HomeServlet extends HttpServlet {
    private static final PublicDataCache<HomeDao.Snapshot> SNAPSHOTS = new PublicDataCache<>(10, 8);
    private static final PublicDataCache<Map<String,List<List<String>>>> STANDINGS = new PublicDataCache<>(10, 8);
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pagePath","/home");
        req.setAttribute("title","Trang chủ");
        req.setAttribute("scoped",true);
        req.setAttribute("teamLogos",TeamLogos.BY_CODE);
        long started=System.nanoTime();
        try {
            var publicSeasons=new SeasonDao().findPublicWithRegistration();
            List<SeasonOption> seasons=publicSeasons.seasons();
            Long selected=SeasonSelection.select(req.getParameter("season"),seasons);
            req.setAttribute("seasons",seasons);
            req.setAttribute("selectedSeason",selected);
            if (selected!=null) {
                for (SeasonOption s:seasons) if(s.getId()==selected) req.setAttribute("seasonLabel",s.getLabel());
                HomeDao dao=new HomeDao();
                req.setAttribute("registrationAvailable",publicSeasons.registrationOpen().contains(selected));
                var snapshot=SNAPSHOTS.get(selected,()->dao.snapshot(selected));
                var info=snapshot.seasonInfo();
                if(!info.isEmpty()) req.setAttribute("seasonInfo",info.get(0));
                var summary=snapshot.summary();
                if(!summary.isEmpty()) req.setAttribute("summary",summary.get(0));
                req.setAttribute("clubs",snapshot.clubs());
                var featured=snapshot.featured();
                req.setAttribute("scoreRail",featured);
                req.setAttribute("homeScorers",snapshot.scorers());
                if(!featured.isEmpty()) req.setAttribute("featured",featured.get(0));
                req.setAttribute("homeNews",snapshot.news());
                req.setAttribute("groupStandings",STANDINGS.get(selected,()->dao.standings(selected)));
            }
        } catch (IllegalArgumentException e) {
            resp.setStatus(400); req.setAttribute("message",e.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req,resp); return;
        } catch (SQLException e) {
            getServletContext().log("Home data unavailable; SQLState="+e.getSQLState());
            req.setAttribute("dataUnavailable",true);
        }
        long elapsed=(System.nanoTime()-started)/1_000_000;
        resp.setHeader("Server-Timing","home-data;dur="+elapsed);
        if(elapsed>=1000) getServletContext().log("Slow home data: "+elapsed+"ms");
        req.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(req,resp);
    }
}
