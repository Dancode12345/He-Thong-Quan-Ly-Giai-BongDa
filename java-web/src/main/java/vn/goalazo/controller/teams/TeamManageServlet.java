package vn.goalazo.controller.teams;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.dao.teams.*;
import vn.goalazo.model.teams.*;
import vn.goalazo.service.teams.TeamService;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import static vn.goalazo.controller.teams.TeamsRequestSupport.*;

@WebServlet("/manage/teams")
public final class TeamManageServlet extends HttpServlet {
    private final TeamService service=new TeamService(new JdbcTeamDao(),new JdbcPlayerDao());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            var v=viewer(req);var choices=available(v);req.setAttribute("availableSeasons",choices);
            if(choices.isEmpty()&&!v.isSuperAdmin())throw new SecurityException("Chưa có quyền tại mùa giải nào.");
            if(!choices.isEmpty()){
                long sid=req.getParameter("season")==null?choices.get(0).getId():requirePositiveLong(req.getParameter("season"),"mùa giải");
                if(choices.stream().noneMatch(s->s.getId()==sid))throw new SecurityException("Không có quyền trong mùa giải.");
                var s=season(sid);var a=actor(v,sid,"admin","secretary","coach","referee");
                req.setAttribute("selectedSeason",sid);req.setAttribute("seasonInfo",s);
                req.setAttribute("organizer",a.isOrganizer());req.setAttribute("rosterEditable",s.isRosterEditable()&&(a.isOrganizer()||!s.isRegistrationClosed())&&!a.isReferee());
                req.setAttribute("canRegister",s.isRosterEditable()&&!s.isRegistrationClosed()&&!a.isReferee());
                req.setAttribute("teams",a.isReferee()?List.of():service.getSeasonTeamsForManage(a,sid));
                req.setAttribute("matchLinks",matchLinks(v,s));
                if(a.isOrganizer())req.setAttribute("coaches",coachOptions(s));
            }
            req.setAttribute("title","Quản lý đội bóng");req.setAttribute("pagePath","/manage/teams");req.setAttribute("scoped",false);
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-teams.jsp").forward(req,res);
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            String action=req.getParameter("action");if(action==null)throw new IllegalArgumentException("Thiếu thao tác.");
            long sid=requirePositiveLong(req.getParameter("seasonId"),"mùa giải");
            write(req,sid,action,action.endsWith("registration")?"seasons":"teams",v->{
                TeamsActor a=manager(v,sid);
                return switch(action){
                    case "register"->service.registerTeam(a,sid,req.getParameter("name"),req.getParameter("shortName"),req.getParameter("city"),req.getParameter("homeColor"),req.getParameter("awayColor"),req.getParameter("coachName"),req.getParameter("managementJson")).getTeamId();
                    case "review"->{long tid=requirePositiveLong(req.getParameter("teamId"),"đội");team(tid,sid);service.reviewTeam(a,tid,req.getParameter("status"),req.getParameter("reviewNote"));yield tid;}
                    case "update_profile"->{long tid=requirePositiveLong(req.getParameter("teamId"),"đội");team(tid,sid);service.updateClubProfile(a,tid,req.getParameter("shortName"),req.getParameter("city"),req.getParameter("homeColor"),req.getParameter("awayColor"),req.getParameter("coachName"),req.getParameter("managementJson"));yield tid;}
                    case "assign_coach"->{if(!a.isOrganizer())throw new SecurityException("Chỉ BTC phân công HLV.");long tid=requirePositiveLong(req.getParameter("teamId"),"đội");team(tid,sid);assignCoach(tid,sid,requirePositiveLong(req.getParameter("coachId"),"HLV"));yield tid;}
                    case "close_registration"->{service.closeSeasonRegistration(a,sid);yield sid;}
                    case "reopen_registration"->{service.reopenSeasonRegistration(a,sid);yield sid;}
                    default->throw new IllegalArgumentException("Thao tác không hợp lệ.");
                };
            });
            redirect(req,res,"/manage/teams?season="+sid+"&saved=1");
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
}
