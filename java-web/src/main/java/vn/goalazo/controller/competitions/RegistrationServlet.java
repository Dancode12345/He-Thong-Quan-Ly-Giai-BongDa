package vn.goalazo.controller.competitions;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import vn.goalazo.dao.competitions.RegistrationDao;
import vn.goalazo.security.AttemptLimiter;
import vn.goalazo.service.competitions.CompetitionRules;

@WebServlet("/registration")
public final class RegistrationServlet extends HttpServlet {
    private final RegistrationDao dao=new RegistrationDao();
    private final AttemptLimiter limiter=new AttemptLimiter();
    private void page(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            var seasons=dao.available();
            req.setAttribute("openSeasons",seasons);
            req.setAttribute("title","Đăng ký đội bóng");req.setAttribute("pagePath","/registration");
            res.setHeader("Cache-Control","no-store");
            req.getRequestDispatcher("/WEB-INF/views/competitions/registration.jsp").forward(req,res);
        }catch(SQLException e){getServletContext().log("Registration read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{page(req,res);}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            long sid=CompetitionRules.id(req.getParameter("season"));
            String ip=req.getRemoteAddr();
            if(!limiter.allow("registration:"+ip,ip)){res.setStatus(429);req.setAttribute("error","Đã gửi quá nhiều yêu cầu. Thử lại sau 10 phút.");page(req,res);return;}
            dao.submit(sid,req.getParameter("name"),ip);
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/registration?saved=1");
        }catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("error",e.getMessage());page(req,res);}
        catch(SQLException e){getServletContext().log("Registration write SQLState="+e.getSQLState());res.setStatus(409);req.setAttribute("error","Không lưu được yêu cầu. Kiểm tra tên đội có bị trùng hoặc giải đã đóng.");page(req,res);}
    }
}
