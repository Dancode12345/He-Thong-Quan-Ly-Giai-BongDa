package vn.goalazo.controller.admin;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.dao.admin.WorkspaceDao;
import vn.goalazo.security.SessionAuth;
import java.io.IOException;
import java.sql.SQLException;
@WebServlet({"/manage/roster","/manage/fixtures","/manage/content","/manage/staff"})
public final class WorkspaceServlet extends HttpServlet {
    private final WorkspaceDao dao=new WorkspaceDao();
    private static String kind(HttpServletRequest r){return r.getServletPath().substring("/manage/".length());}
    private static String tab(HttpServletRequest req){
        String kind=kind(req),requested=req.getParameter("tab"),action=req.getParameter("action");
        if("POST".equals(req.getMethod())&&action!=null){
            if(kind.equals("roster"))return action.startsWith("player_")?"players":action.equals("group_create")||action.equals("team_group")?"groups":"teams";
            if(kind.equals("content"))return action.startsWith("regulation_")?"rules":"news";
        }
        return switch(kind){
            case "roster" -> "groups".equals(requested)?"groups":"players".equals(requested)?"players":"teams";
            case "fixtures" -> "standings".equals(requested)?"standings":"matches";
            case "content" -> "rules".equals(requested)?"rules":"news";
            default -> "staff";
        };
    }
    private void page(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            String kind=kind(req);var p=dao.load(SessionAuth.current(req),kind,req.getParameter("season"));
            req.setAttribute("workspaceTab",tab(req));
            if(kind.equals("fixtures")&&p.selected()!=null&&tab(req).equals("standings"))req.setAttribute("standingGroups",new vn.goalazo.dao.home.HomeDao().standings(p.selected().id()));
            req.setAttribute("workspaceKind",kind);req.setAttribute("available",p.seasons());req.setAttribute("scope",p.selected());req.setAttribute("editable",p.editable());req.setAttribute("rosterEditable",p.rosterEditable());req.setAttribute("workspaceData",p.data());
            req.setAttribute("pagePath",req.getServletPath());req.setAttribute("title",switch(kind){case "roster"->"Đội & cầu thủ";case "fixtures"->"Lịch & kết quả";case "content"->"Tin tức & điều lệ";default->"Nhân sự & phân công";});
            req.getRequestDispatcher("/WEB-INF/views/admin/workspace.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.sendError(400);}
        catch(SQLException e){getServletContext().log("Workspace read SQLState="+e.getSQLState());res.sendError(503);}
    }
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{page(req,res);}
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        try{
            long sid=vn.goalazo.service.competitions.CompetitionRules.id(req.getParameter("season"));
            dao.execute(SessionAuth.current(req),kind(req),Long.toString(sid),req.getParameterMap(),req.getRemoteAddr());
            res.setStatus(303);res.setHeader("Location",req.getContextPath()+req.getServletPath()+"?season="+sid+"&tab="+tab(req)+"&saved=1");
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.setStatus(400);req.setAttribute("error",e.getMessage());page(req,res);}
        catch(SQLException e){getServletContext().log("Workspace write SQLState="+e.getSQLState());res.setStatus(409);req.setAttribute("error","Không lưu được dữ liệu. Kiểm tra thông tin trùng hoặc ràng buộc.");page(req,res);}
    }
}
