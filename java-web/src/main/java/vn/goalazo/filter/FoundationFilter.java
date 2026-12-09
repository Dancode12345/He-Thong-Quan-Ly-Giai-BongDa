package vn.goalazo.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import vn.goalazo.config.Database;
import vn.goalazo.service.PublicDataCache;
import java.util.Set;
import vn.goalazo.security.*;
import vn.goalazo.dao.system.AuthDao;

@WebFilter("/*")
public final class FoundationFilter implements Filter {
    // Fail closed until each member's routes have passed a security review.
    private static final Set<String> WRITE_ROUTES=Set.of("/registration","/login","/logout","/account/password","/manage/system","/manage/competitions","/manage/data","/manage/roster","/manage/fixtures","/manage/content","/manage/staff","/manage/results","/manage/discipline","/manage/content/news","/manage/content/regulations","/manage/statistics","/manage/teams","/manage/teams/players","/manage/teams/lineups");
    private static final Set<String> MANAGE_ROUTES=Set.of("/manage","/manage/system","/manage/competitions","/manage/data","/manage/export","/manage/roster","/manage/fixtures","/manage/content","/manage/staff","/manage/results","/manage/discipline","/manage/content/news","/manage/content/regulations","/manage/statistics","/manage/teams","/manage/teams/players","/manage/teams/lineups");
    private static final Set<String> FIXTURE_ROUTES=Set.of("/manage/fixtures/groups","/manage/fixtures/draw","/manage/fixtures/roundrobin","/manage/fixtures/knockout","/manage/fixtures/schedule","/manage/fixtures/officials");
    private static final Set<String> FIXTURE_READ=Set.of("admin","secretary"), FIXTURE_WRITE=Set.of("admin");
    private static boolean authorizeFixture(HttpServletRequest req,HttpServletResponse res,Viewer viewer,String path,boolean post)throws IOException{
        String[] values=req.getParameterValues("seasonId");
        long season;
        try{if(values==null||values.length!=1)throw new NumberFormatException();season=Long.parseLong(values[0].trim());if(season<=0)throw new NumberFormatException();}
        catch(NumberFormatException e){res.sendError(400,"Mùa giải không hợp lệ.");return false;}
        String group=req.getParameter("groupId");
        if(path.endsWith("/roundrobin")&&group!=null&&!group.isBlank()){
            try{if(Long.parseLong(group.trim())<=0)throw new NumberFormatException();}
            catch(NumberFormatException e){res.sendError(400,"Bảng đấu không hợp lệ.");return false;}
        }
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement(
            "SELECT competition_id,status,format,registration_closed,(SELECT COUNT_BIG(*) FROM dbo.matches m WHERE m.season_id=s.season_id) AS match_count FROM dbo.seasons s WHERE season_id=?")){
            p.setLong(1,season);
            try(ResultSet r=p.executeQuery()){
                if(!r.next()||viewer==null||!viewer.allows(r.getLong("competition_id"),season,post?FIXTURE_WRITE:FIXTURE_READ)){res.sendError(403);return false;}
                if(!post)return true;
                String status=r.getString("status"),format=r.getString("format");
                if(Set.of("finished","cancelled").contains(status)){res.sendError(409,"Giải đã khóa.");return false;}
                if(path.endsWith("/groups")||path.endsWith("/draw")){
                    if(!"groups".equals(format)||!Set.of("draft","scheduled").contains(status)||r.getLong("match_count")>0){res.sendError(409,"Chỉ thay đổi bảng của giải vòng bảng trước khi sinh lịch.");return false;}
                }else if(path.endsWith("/roundrobin")){
                    if(!"scheduled".equals(status)||!r.getBoolean("registration_closed")||!Set.of("groups","roundrobin","double_roundrobin").contains(format)){res.sendError(409,"Chỉ sinh lịch vòng tròn khi giải đã lên lịch và đóng đăng ký.");return false;}
                    boolean hasGroup=group!=null&&!group.isBlank();
                    if("groups".equals(format)!=hasGroup){res.sendError(400,"Chọn phạm vi bảng đúng thể thức giải.");return false;}
                }else if(path.endsWith("/knockout")){
                    if(!Set.of("groups","knockout").contains(format)||!Set.of("scheduled","ongoing").contains(status)||!r.getBoolean("registration_closed")){res.sendError(409,"Thể thức hoặc trạng thái chưa cho phép sinh vòng loại trực tiếp.");return false;}
                    if("groups".equals(format)){
                        try(PreparedStatement q=c.prepareStatement("SELECT COUNT_BIG(CASE WHEN status='finished' THEN 1 END),COUNT_BIG(CASE WHEN status NOT IN ('finished','cancelled') THEN 1 END) FROM dbo.matches WHERE season_id=? AND stage='group'")){
                            q.setLong(1,season);
                            try(ResultSet x=q.executeQuery()){if(!x.next()||x.getLong(1)==0||x.getLong(2)>0){res.sendError(409,"Hoàn thành vòng bảng trước.");return false;}}
                        }
                    }
                }else if(!Set.of("scheduled","ongoing").contains(status)){res.sendError(409,"Giải chưa mở lịch thi đấu.");return false;}
            }
        }catch(SQLException e){req.getServletContext().log("Fixture authorization SQLState="+e.getSQLState());res.sendError(503);return false;}
        return true;
    }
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
        if(!"GET".equals(method)&&!"HEAD".equals(method)&&(!post||!(WRITE_ROUTES.contains(path)||FIXTURE_ROUTES.contains(path)))){res.sendError(405);return;}
        if(manage&&!MANAGE_ROUTES.contains(path)&&!FIXTURE_ROUTES.contains(path)){res.sendError(403);return;}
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
        if(FIXTURE_ROUTES.contains(path)&&!authorizeFixture(req,res,v,path,post))return;
        if(v!=null||login||registration){req.setAttribute("csrf",SessionAuth.token(req.getSession(true)));}
        // Only packaged static assets can be browser-cached. Never cache session pages or exports.
        if(!post && v==null && path.startsWith("/assets/")
            && path.matches("(?i)^/assets/[a-z0-9_./-]+\\.(css|js|svg|webp|png|jpe?g|gif|woff2?|ico)$")
            && !path.contains("..") && req.getServletContext().getResource(path)!=null){
            boolean code=path.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(css|js)$");
            res.setHeader("Cache-Control",code?"public, max-age=300, must-revalidate":"public, max-age=3600, must-revalidate");
        }
        try {
            chain.doFilter(request,response);
        } finally {
            // Invalidate even if a handler throws after committing a database update.
            if(post) PublicDataCache.invalidateAll();
        }
    }
}
