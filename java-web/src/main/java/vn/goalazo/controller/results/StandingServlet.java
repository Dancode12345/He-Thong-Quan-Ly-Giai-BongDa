package vn.goalazo.controller.results;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.results.StandingDao;
import java.io.IOException;
import java.sql.SQLException;
import static vn.goalazo.dao.results.ResultStore.*;
@WebServlet("/standings")
public final class StandingServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try(var c=Database.open()){
            var dao=new StandingDao();var seasons=dao.publicSeasons(c);req.setAttribute("seasons",seasons);
            if(!seasons.isEmpty()){long season=req.getParameter("season")==null?num(seasons.get(0),"season_id"):id(req.getParameter("season"));if(seasons.stream().noneMatch(s->num(s,"season_id")==season)){res.sendError(404);return;}req.setAttribute("seasonId",season);req.setAttribute("selectedSeason",season);req.setAttribute("standingRows",dao.display(dao.standings(c,season)));}
            req.setAttribute("title","Bảng xếp hạng");req.setAttribute("pagePath","/standings");req.getRequestDispatcher("/WEB-INF/views/results/standings.jsp").forward(req,res);
        }catch(IllegalArgumentException e){res.sendError(400);}catch(SQLException e){getServletContext().log("Standings SQLState="+e.getSQLState());res.sendError(503);}
    }
}
