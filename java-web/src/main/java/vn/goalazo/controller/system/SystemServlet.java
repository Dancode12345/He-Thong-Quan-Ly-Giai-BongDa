package vn.goalazo.controller.system;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import vn.goalazo.dao.system.SystemDao;
import vn.goalazo.security.*;

@WebServlet("/manage/system")
public final class SystemServlet extends HttpServlet {
    private final SystemDao dao=new SystemDao();
    private static String tab(HttpServletRequest req){
        if("POST".equals(req.getMethod())){
            String action=req.getParameter("action");
            if("grant".equals(action)||"revoke".equals(action))return "staff";
            if("create".equals(action)||"toggle".equals(action)||"reset_password".equals(action))return "accounts";
        }
        String tab=req.getParameter("tab");
        return switch(tab==null?"":tab){case "staff","audit","accounts" -> tab;default -> "accounts";};
    }
    private void page(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            SystemDao.Overview o=dao.overview(SessionAuth.current(req));
            req.setAttribute("users",o.users());req.setAttribute("grants",o.roles());
            req.setAttribute("competitions",o.competitions());req.setAttribute("seasons",o.seasons());req.setAttribute("auditRows",o.audit());
            req.setAttribute("activeTab",tab(req));
            req.setAttribute("title","Tài khoản và nhật ký");req.setAttribute("pagePath","/manage/system");
            req.getRequestDispatcher("/WEB-INF/views/system/system.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(SQLException e){getServletContext().log("System read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{page(req,res);}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            dao.execute(SessionAuth.current(req),req.getParameter("action"),req.getParameterMap(),req.getRemoteAddr());
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/system?tab="+tab(req)+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("error",e.getMessage());page(req,res);}
        catch(SQLException e){
            getServletContext().log("System write SQLState="+e.getSQLState());
            res.setStatus(409);req.setAttribute("error","Không lưu được. Kiểm tra dữ liệu trùng hoặc phạm vi quyền.");page(req,res);
        }
    }
}
