package vn.goalazo.controller.statistics;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.statistics.StatisticsDao;
import vn.goalazo.model.statistics.PlayerStat;
import vn.goalazo.service.SeasonSelection;
import vn.goalazo.service.PublicDataCache;
import vn.goalazo.service.statistics.Leaderboard;

@WebServlet("/statistics")
public final class StatisticsServlet extends HttpServlet {
    private static final PublicDataCache<List<PlayerStat>> TOTALS = new PublicDataCache<>(10, 8);
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        req.setAttribute("title","Thống kê cầu thủ");req.setAttribute("pagePath","/statistics");req.setAttribute("scoped",true);
        long started=System.nanoTime();
        try{
            var seasons=new SeasonDao().findPublic();Long selected=SeasonSelection.select(req.getParameter("season"),seasons);
            req.setAttribute("seasons",seasons);req.setAttribute("selectedSeason",selected);
            if(selected!=null)for(var s:seasons)if(s.getId()==selected)req.setAttribute("seasonLabel",s.getLabel());
            List<PlayerStat> rows=selected==null?List.of():TOTALS.get(selected,()->StatisticsDao.totals(selected));
            req.setAttribute("scorers",Leaderboard.rank(rows,false));req.setAttribute("assistLeaders",Leaderboard.rank(rows,true));
            long elapsed=(System.nanoTime()-started)/1_000_000;
            res.setHeader("Server-Timing","statistics-data;dur="+elapsed);
            if(elapsed>=1000)getServletContext().log("Slow statistics data: "+elapsed+"ms");
            req.getRequestDispatcher("/WEB-INF/views/statistics/index.jsp").forward(req,res);
        }catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("message",e.getMessage());req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req,res);}
        catch(SQLException e){getServletContext().log("Statistics SQLState="+e.getSQLState());res.setStatus(503);req.setAttribute("message","Chưa kết nối được SQL Server hoặc chưa khởi tạo schema.");req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req,res);}
    }
}
