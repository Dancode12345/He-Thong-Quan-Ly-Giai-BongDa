package vn.goalazo.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import vn.goalazo.security.*;
import vn.goalazo.dao.system.AuthDao;

@WebFilter("/*")
public final class FoundationFilter implements Filter {
    // Fail closed until each member's routes have passed a security review.
    private static final Set<String> WRITE_ROUTES=Set.of("/registration","/login","/logout","/account/password","/manage/system","/manage/competitions","/manage/data","/manage/roster","/manage/teams","/manage/teams/players","/manage/teams/lineups","/manage/fixtures","/manage/content","/manage/staff");
    private static final Set<String> MANAGE_ROUTES=Set.of("/manage","/manage/system","/manage/competitions","/manage/data","/manage/export","/manage/roster","/manage/teams","/manage/teams/players","/manage/teams/lineups","/manage/fixtures","/manage/content","/manage/staff");
    @Override public void doFilter(ServletRequest request,ServletResponse response,FilterChain chain)throws IOException,ServletException{
        request.setCharacterEncoding("UTF-8");response.setCharacterEncoding("UTF-8");
        HttpServletRequest req=(HttpServletRequest)request;HttpServletResponse res=(HttpServletResponse)response;
        res.setHeader("X-Content-Type-Options","nosniff");
        res.setHeader("X-Frame-Options","DENY");
        res.setHeader("Referrer-Policy","same-origin");
        res.setHeader("Content-Security-Policy","default-src 'self'; style-src 'self'; img-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");
        String path=req.getServletPath();
        boolean manage=path.equals("/manage")||path.startsWith("/manage/");
        boolean account=path.startsWith("/account/")||path.equals("/logout");
        boolean login=path.equals("/login");boolean registration=path.equals("/registration");
        String method=req.getMethod();boolean post="POST".equals(method);
        if(!"GET".equals(method)&&!"HEAD".equals(method)&&(!post||!WRITE_ROUTES.contains(path))){res.sendError(405);return;}
        if(manage&&!MANAGE_ROUTES.contains(path)){res.sendError(403);return;}
        Viewer v=SessionAuth.cached(req);
        if(manage||account||login){
            res.setHeader("Cache-Control","no-store");
            if(v!=null){
                try{v=new AuthDao().refresh(v);}
                catch(SQLException e){req.getServletContext().log("Auth refresh failed; SQLState="+e.getSQLState());res.sendError(503);return;}
                if(v==null)SessionAuth.end(req);else req.getSession(false).setAttribute(SessionAuth.USER,v);
            }
            if((manage||account)&&v==null){res.sendError(403);return;}
        }
        if(v!=null){req.setAttribute("viewer",v);res.setHeader("Cache-Control","no-store");}
        if(post){try{if(!SessionAuth.valid(req)){res.sendError(403);return;}}catch(IllegalStateException e){res.sendError(413);return;}}
        if(v!=null||login||registration){req.setAttribute("csrf",SessionAuth.token(req.getSession(true)));}
        chain.doFilter(request,response);
    }
}
