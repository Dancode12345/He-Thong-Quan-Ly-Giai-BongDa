package vn.goalazo.controller.discipline;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.security.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.discipline.DisciplineStore;
import java.io.IOException;
import java.sql.SQLException;
import static vn.goalazo.dao.results.ResultStore.*;

@WebServlet("/manage/discipline")
public final class DisciplineServlet extends HttpServlet {
    private final DisciplineStore store=new DisciplineStore();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        Viewer viewer=SessionAuth.current(req);try(var c=Database.open()){
            permitted(viewer!=null);var available=seasons(c,viewer).stream().filter(s->viewer.allows(num(s,"competition_id"),num(s,"season_id"),java.util.Set.of("admin","secretary","coach"))).toList();req.setAttribute("seasons",available);
            if(available.isEmpty()&&!viewer.isSuperAdmin()){res.sendError(403);return;}
            if(req.getParameter("season")!=null){long requested=id(req.getParameter("season"));permitted(available.stream().anyMatch(s->num(s,"season_id")==requested));}
            if(!available.isEmpty()){
                long season=req.getParameter("season")==null?num(available.get(0),"season_id"):id(req.getParameter("season"));Scope scope=scope(c,viewer,season);permitted(scope.organizer()||scope.coach());
                req.setAttribute("seasonId",season);req.setAttribute("organizer",scope.organizer());req.setAttribute("coach",scope.coach());
                req.setAttribute("teams",store.teams(c,scope,viewer));req.setAttribute("players",store.players(c,scope,viewer));req.setAttribute("cases",store.cases(c,scope,viewer));req.setAttribute("appeals",store.appeals(c,scope,viewer));req.setAttribute("finances",store.finances(c,scope,viewer));req.setAttribute("matches",matches(c,scope,viewer).stream().filter(m->"finished".equals(str(m,"status"))&&java.util.Set.of("none","approved").contains(str(m,"review_state"))).toList());
            }
            req.setAttribute("title","Kỷ luật & khiếu nại");req.setAttribute("pagePath",req.getServletPath());req.getRequestDispatcher("/WEB-INF/views/discipline/manage.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}catch(SQLException e){getServletContext().log("Discipline SQLState="+e.getSQLState());res.sendError(503,"Kiểm tra kết nối và migration 07.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{Viewer viewer=SessionAuth.current(req);permitted(viewer!=null&&SessionAuth.valid(req));long season=id(req.getParameter("season"));store.execute(viewer,season,req.getParameter("action"),req.getParameterMap(),req.getRemoteAddr());res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/discipline?season="+season+"&saved=1");}
        catch(SecurityException e){res.sendError(403);}catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}catch(SQLException e){getServletContext().log("Discipline write SQLState="+e.getSQLState());res.sendError(409,"Không thể lưu, kiểm tra dữ liệu.");}
    }
}
