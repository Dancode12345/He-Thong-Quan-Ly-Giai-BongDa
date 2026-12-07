package vn.goalazo.controller.system;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.security.*;

@WebServlet("/manage")
public final class DashboardServlet extends HttpServlet {
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws IOException,ServletException{
        Viewer v=SessionAuth.current(req);
        if(v==null){res.sendError(403);return;}
        try(Connection c=Database.open()){
            List<List<String>> roles=new ArrayList<>();
            try(PreparedStatement p=c.prepareStatement("""
                SELECT CASE r.role WHEN 'super_admin' THEN N'Quản trị hệ thống' WHEN 'admin' THEN N'Ban tổ chức'
                    WHEN 'secretary' THEN N'Thư ký' WHEN 'referee' THEN N'Trọng tài' WHEN 'coach' THEN N'HLV / Đội trưởng' END,
                    COALESCE(c.name,N'Toàn hệ thống'),COALESCE(s.name,N'Tất cả mùa')
                FROM dbo.user_roles r LEFT JOIN dbo.competitions c ON c.competition_id=r.competition_id
                LEFT JOIN dbo.seasons s ON s.season_id=r.season_id WHERE r.user_id=?
                """)){
                p.setLong(1,v.id());try(ResultSet r=p.executeQuery()){while(r.next())roles.add(List.of(r.getString(1),r.getString(2),r.getString(3)));}
            }
            Set<String> all=Set.of("admin","secretary","referee","coach");
            Set<Long> competitions=new HashSet<>();long seasons=0;
            try(PreparedStatement p=c.prepareStatement("SELECT competition_id,season_id FROM dbo.seasons");ResultSet r=p.executeQuery()){
                while(r.next()){long comp=r.getLong(1),season=r.getLong(2);if(v.allows(comp,season,all)){competitions.add(comp);seasons++;}}
            }
            try(PreparedStatement p=c.prepareStatement("SELECT competition_id FROM dbo.competitions");ResultSet r=p.executeQuery()){
                while(r.next()){long comp=r.getLong(1);if(v.allows(comp,null,all))competitions.add(comp);}
            }
            var snapshot=new vn.goalazo.dao.system.DashboardDao().load(v,req.getParameter("season"));
            req.setAttribute("managedSeasons",snapshot.seasons());
            java.util.Map<String,Long> statusCounts=new java.util.LinkedHashMap<>();
            for(String state:java.util.List.of("draft","scheduled","ongoing","finished","cancelled"))statusCounts.put(state,snapshot.seasons().stream().filter(s->state.equals(s.status())).count());
            req.setAttribute("statusCounts",statusCounts);
            req.setAttribute("managed",snapshot.selected());
            req.setAttribute("counts",snapshot.counts());
            req.setAttribute("nextMatches",snapshot.nextMatches());
            req.setAttribute("activity",snapshot.activity());
            req.setAttribute("tasks",snapshot.tasks());
            req.setAttribute("champion",snapshot.champion());
            req.setAttribute("userCount",snapshot.users());
            req.setAttribute("roles",roles);req.setAttribute("competitionCount",competitions.size());req.setAttribute("seasonCount",seasons);
            req.setAttribute("title","Tổng quan điều hành");req.setAttribute("pagePath","/manage");
            req.getRequestDispatcher("/WEB-INF/views/system/dashboard.jsp").forward(req,res);
        }catch(SecurityException e){res.sendError(403);}
        catch(IllegalArgumentException e){res.sendError(400);}
        catch(SQLException e){getServletContext().log("Dashboard SQLState="+e.getSQLState());res.sendError(503);}
    }
}
