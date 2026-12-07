package vn.goalazo.controller.system;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import vn.goalazo.dao.system.AuthDao;
import vn.goalazo.security.*;

@WebServlet({"/login","/logout","/account/password"})
public final class AuthServlet extends HttpServlet {
    private final AuthDao auth=new AuthDao();
    private final AttemptLimiter limiter=new AttemptLimiter();
    private void page(HttpServletRequest req,HttpServletResponse res,String view,String title)throws ServletException,IOException{
        req.setAttribute("title",title);req.setAttribute("pagePath",req.getServletPath());
        req.getRequestDispatcher("/WEB-INF/views/system/"+view+".jsp").forward(req,res);
    }
    private void redirect(HttpServletRequest req,HttpServletResponse res,String path)throws IOException{
        res.setStatus(303);res.setHeader("Location",req.getContextPath()+path);
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        switch(req.getServletPath()){
            case "/login" -> {if(SessionAuth.current(req)!=null){redirect(req,res,"/manage");return;}page(req,res,"login","Đăng nhập");}
            case "/account/password" -> page(req,res,"password","Đổi mật khẩu");
            default -> res.sendError(405);
        }
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        String path=req.getServletPath(),ip=req.getRemoteAddr();
        try{
            if("/logout".equals(path)){
                try{auth.logout(SessionAuth.current(req),ip);}finally{SessionAuth.end(req);}
                redirect(req,res,"/home");return;
            }
            if("/login".equals(path)){
                if(SessionAuth.current(req)!=null){redirect(req,res,"/manage");return;}
                String username=req.getParameter("username"),password=req.getParameter("password");
                if(username==null||!username.matches("[A-Za-z0-9._-]{3,60}")||password==null||password.length()>128){
                    res.setStatus(400);req.setAttribute("error","Tên đăng nhập hoặc mật khẩu không hợp lệ.");page(req,res,"login","Đăng nhập");return;
                }
                username=username.toLowerCase(Locale.ROOT);
                if(!limiter.allow(username,ip)){res.setStatus(429);req.setAttribute("error","Đã thử quá nhiều lần. Hãy thử lại sau 10 phút.");page(req,res,"login","Đăng nhập");return;}
                Viewer v=auth.login(username,password,ip);
                if(v==null){res.setStatus(401);req.setAttribute("error","Tên đăng nhập hoặc mật khẩu không chính xác.");page(req,res,"login","Đăng nhập");return;}
                SessionAuth.start(req,v);redirect(req,res,"/manage");return;
            }
            Viewer v=SessionAuth.current(req);
            String current=req.getParameter("current"),next=req.getParameter("replacement"),confirm=req.getParameter("confirm");
            if(!PasswordHash.acceptable(next)||!next.equals(confirm)||next.equals(current)){
                res.setStatus(400);req.setAttribute("error","Mật khẩu mới phải khác mật khẩu cũ, có 12–128 ký tự và khớp xác nhận.");page(req,res,"password","Đổi mật khẩu");return;
            }
            if(!limiter.allow("password:"+v.id(),ip)){res.setStatus(429);req.setAttribute("error","Đã thử quá nhiều lần. Hãy thử lại sau 10 phút.");page(req,res,"password","Đổi mật khẩu");return;}
            if(!auth.changePassword(v,current,next,ip)){res.setStatus(400);req.setAttribute("error","Không đổi được mật khẩu. Kiểm tra mật khẩu hiện tại.");page(req,res,"password","Đổi mật khẩu");return;}
            SessionAuth.end(req);redirect(req,res,"/login?changed=1");
        }catch(SQLException e){
            getServletContext().log("Authentication database error; SQLState="+e.getSQLState());
            res.setStatus(503);req.setAttribute("error","Cơ sở dữ liệu chưa sẵn sàng. Vui lòng thử lại.");
            if("/logout".equals(path))res.sendError(503);else page(req,res,"/login".equals(path)?"login":"password","Tài khoản");
        }
    }
}
