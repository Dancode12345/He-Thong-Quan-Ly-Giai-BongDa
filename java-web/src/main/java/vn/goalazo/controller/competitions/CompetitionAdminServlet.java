package vn.goalazo.controller.competitions;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import vn.goalazo.dao.competitions.CompetitionAdminDao;
import vn.goalazo.security.SessionAuth;

@WebServlet("/manage/competitions")
public final class CompetitionAdminServlet extends HttpServlet {
    private final CompetitionAdminDao dao=new CompetitionAdminDao();
    private static String tab(HttpServletRequest req){
        String action=req.getParameter("action");
        if("POST".equals(req.getMethod())&&action!=null){
            if(action.startsWith("competition_"))return "competitions";
            if(action.startsWith("season_")||"tournament_create".equals(action))return "seasons";
            if(action.startsWith("venue_"))return "venues";
            if(action.startsWith("announcement_"))return "announcements";
        }
        String tab=req.getParameter("tab");
        return switch(tab==null?"":tab){case "competitions","seasons","venues","announcements" -> tab;default -> "seasons";};
    }
    private void page(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            var o=dao.overview(SessionAuth.current(req));
            req.setAttribute("competitions",o.competitions());req.setAttribute("seasons",o.seasons());
            req.setAttribute("venues",o.venues());req.setAttribute("announcements",o.announcements());
            req.setAttribute("activeTab",tab(req));
            req.setAttribute("title","Quản lý giải đấu");req.setAttribute("pagePath","/manage/competitions");
            req.getRequestDispatcher("/WEB-INF/views/competitions/manage.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(SQLException e){getServletContext().log("Competition admin read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{page(req,res);}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            dao.execute(SessionAuth.current(req),req.getParameter("action"),req.getParameterMap(),req.getRemoteAddr());
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/competitions?tab="+tab(req)+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("error",e.getMessage());page(req,res);}
        catch(SQLException e){
            getServletContext().log("Competition admin write SQLState="+e.getSQLState());
            res.setStatus(409);req.setAttribute("error","Không lưu được. Kiểm tra dữ liệu trùng, ràng buộc hoặc kết nối.");page(req,res);
        }
    }
}
