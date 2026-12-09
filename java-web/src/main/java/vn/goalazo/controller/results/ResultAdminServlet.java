package vn.goalazo.controller.results;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.security.*;
import vn.goalazo.config.Database;
import vn.goalazo.dao.results.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import static vn.goalazo.dao.results.ResultStore.*;

@WebServlet("/manage/results")
public final class ResultAdminServlet extends HttpServlet {
    private final ResultStore store=new ResultStore();
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        Viewer viewer=SessionAuth.current(req);try(var c=Database.open()){
            permitted(viewer!=null);var seasons=seasons(c,viewer);req.setAttribute("seasons",seasons);
            if(seasons.isEmpty()&&!viewer.isSuperAdmin()){res.sendError(403);return;}
            if(req.getParameter("season")!=null){long requested=id(req.getParameter("season"));permitted(seasons.stream().anyMatch(s->num(s,"season_id")==requested));}
            if(!seasons.isEmpty()){
                long season=req.getParameter("season")==null?num(seasons.get(0),"season_id"):id(req.getParameter("season"));Scope scope=scope(c,viewer,season);
                req.setAttribute("seasonId",season);req.setAttribute("organizer",scope.organizer());var matches=matches(c,scope,viewer);req.setAttribute("matches",matches);
                if(req.getParameter("match")!=null){long matchId=id(req.getParameter("match"));Match match=match(c,scope,matchId,false);boolean ref=referee(c,scope,match,viewer);
                    permitted(scope.organizer()||ref||coach(c,scope,match,viewer));var m=matches.stream().filter(row->num(row,"match_id")==matchId).findFirst().orElseThrow(()->new IllegalArgumentException("Trận chưa đủ đội."));
                    var report=report(c,matchId);req.setAttribute("selected",m);req.setAttribute("report",report);req.setAttribute("mayEdit",(scope.organizer()||ref)&&"ongoing".equals(scope.status())&&"live".equals(match.status())&&editable(report));
                    req.setAttribute("mayStart",(scope.organizer()||ref)&&"ongoing".equals(scope.status())&&"upcoming".equals(match.status())&&editable(report));
                    boolean reviewable=scope.organizer()&&"ongoing".equals(scope.status())&&"live".equals(match.status())&&"submitted".equals(str(report,"review_state"))&&!bit(report,"is_locked");
                    req.setAttribute("mayReturn",reviewable);
                    req.setAttribute("mayApprove",reviewable&&num(report,"submitted_by")!=viewer.id());
                    req.setAttribute("mayReopen",scope.organizer()&&"ongoing".equals(scope.status())&&"finished".equals(match.status())&&"approved".equals(str(report,"review_state"))&&bit(report,"is_locked")&&match.next()==null);
                    req.setAttribute("homeId",match.home());req.setAttribute("awayId",match.away());
                    if(scope.organizer()||ref)req.setAttribute("lineup",MatchEvents.lineup(c,matchId));
                    // Coaches see public events only after approval; no draft report text.
                    if(scope.organizer()||ref||official(match,report))req.setAttribute("events",MatchEvents.events(c,matchId));
                    if(!scope.organizer()&&!ref)req.removeAttribute("report");
                }
                req.setAttribute("standingRows",new StandingDao().display(new StandingDao().standings(c,season)));
            }
            req.setAttribute("title","Kết quả & biên bản");req.setAttribute("pagePath",req.getServletPath());req.getRequestDispatcher("/WEB-INF/views/results/manage.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}catch(SQLException e){getServletContext().log("Results SQLState="+e.getSQLState());res.sendError(503,"Kiểm tra JDBC và migration 07.");}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{Viewer viewer=SessionAuth.current(req);permitted(viewer!=null&&SessionAuth.valid(req));long season=id(req.getParameter("season")),match=id(req.getParameter("match"));
            store.execute(viewer,season,match,req.getParameter("action"),req.getParameterMap(),req.getRemoteAddr());res.setStatus(303);res.setHeader("Location",req.getContextPath()+"/manage/results?season="+season+"&match="+match+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}catch(IllegalArgumentException e){res.sendError(400,e.getMessage());}catch(SQLException e){getServletContext().log("Result write SQLState="+e.getSQLState());res.sendError(409,"Không thể lưu, kiểm tra dữ liệu hoặc migration.");}
    }
}
