package vn.goalazo.controller.statistics;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import vn.goalazo.dao.statistics.GoalEventDao;
import vn.goalazo.security.SessionAuth;
import vn.goalazo.service.statistics.GoalRules;

@WebServlet("/manage/statistics")
public final class GoalEventServlet extends HttpServlet {
    private final GoalEventDao dao=new GoalEventDao();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            var p=dao.load(SessionAuth.current(req),req.getParameter("season"),req.getParameter("match"));
            req.setAttribute("availableSeasons",p.seasons());req.setAttribute("seasonId",p.season());
            req.setAttribute("matches",p.matches());req.setAttribute("selected",p.selected());
            req.setAttribute("players",p.players());req.setAttribute("events",p.events());req.setAttribute("editable",p.editable());
            req.setAttribute("homeGoals",p.homeGoals());req.setAttribute("awayGoals",p.awayGoals());
            req.setAttribute("title","Ghi bàn & kiến tạo");req.setAttribute("pagePath",req.getServletPath());
            req.getRequestDispatcher("/WEB-INF/views/statistics/manage.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}
        catch(SQLException e){getServletContext().log("Statistics read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            if(SessionAuth.current(req)==null||!SessionAuth.valid(req))throw new SecurityException();
            long season=GoalRules.id(req.getParameter("season")),match=GoalRules.id(req.getParameter("match"));
            dao.execute(SessionAuth.current(req),season,match,req.getParameter("action"),req.getParameter("type"),
                req.getParameter("minute"),req.getParameter("player"),req.getParameter("assist"),req.getParameter("event"),req.getRemoteAddr());
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/statistics?season="+season+"&match="+match+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}
        catch(SQLException e){getServletContext().log("Statistics write SQLState="+e.getSQLState());res.sendError(409,"Không lưu được sự kiện. Kiểm tra dữ liệu và thử lại.");}
    }
}
