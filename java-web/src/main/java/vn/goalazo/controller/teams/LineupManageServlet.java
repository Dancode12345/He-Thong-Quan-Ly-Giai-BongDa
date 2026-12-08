package vn.goalazo.controller.teams;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import vn.goalazo.dao.teams.*;
import vn.goalazo.model.teams.*;
import vn.goalazo.service.teams.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import static vn.goalazo.controller.teams.TeamsRequestSupport.*;

@WebServlet("/manage/teams/lineups")
public final class LineupManageServlet extends HttpServlet {
    private final MatchLineupService service=new MatchLineupService(new JdbcTeamDao(),new JdbcPlayerDao(),new JdbcMatchLineupDao());
    private final PlayerService players=new PlayerService(new JdbcTeamDao(),new JdbcPlayerDao());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            long mid=requirePositiveLong(req.getParameter("matchId"),"trận"),tid=requirePositiveLong(req.getParameter("teamId"),"đội");
            var v=viewer(req);var match=match(mid,tid);var team=team(tid);var a=lineupActor(v,match,team,false);var s=season(match.getSeasonId());
            var lineup=service.getLineupForManage(a,mid,tid);
            boolean editable=Set.of("scheduled","ongoing").contains(s.getStatus())&&"upcoming".equals(match.getStatus())&&lineup.stream().noneMatch(e->e.getApprovedAt()!=null);
            req.setAttribute("maySubmit",editable&&!a.isReferee());boolean approve=false;
            try{lineupActor(v,match,team,true);approve=true;}catch(SecurityException ignored){}
            req.setAttribute("mayApprove",editable&&approve&&!lineup.isEmpty());
            req.setAttribute("roster",a.isReferee()?List.of():players.listTeamPlayersForManage(a,tid).stream().filter(p->p.isEligible()&&p.getJerseyNumber()!=null).toList());
            Map<Long,MatchLineupEntry> current=new HashMap<>();for(var e:lineup)current.put(e.getPlayerId(),e);
            req.setAttribute("lineupByPlayer",current);req.setAttribute("lineup",lineup);req.setAttribute("matchId",mid);req.setAttribute("teamId",tid);req.setAttribute("team",team);req.setAttribute("seasonId",match.getSeasonId());req.setAttribute("playersPerSide",s.getPlayersPerSide());
            req.setAttribute("title","Đăng ký đội hình");req.setAttribute("pagePath","/manage/teams/lineups");req.setAttribute("scoped",false);
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-lineup.jsp").forward(req,res);
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            viewer(req);long mid=requirePositiveLong(req.getParameter("matchId"),"trận"),tid=requirePositiveLong(req.getParameter("teamId"),"đội");String action=req.getParameter("action");
            if(!Set.of("submit_lineup","approve_lineup").contains(Objects.toString(action,"")))throw new IllegalArgumentException("Thao tác không hợp lệ.");
            long sid=match(mid,tid).getSeasonId();
            write(req,sid,action,"matches",v->{
                query("SELECT match_id FROM dbo.matches WITH(UPDLOCK,HOLDLOCK) WHERE match_id=? AND season_id=?",mid,sid);
                var match=match(mid,tid);var a=lineupActor(v,match,team(tid),"approve_lineup".equals(action));
                if("submit_lineup".equals(action)){
                    long captain=requirePositiveLong(req.getParameter("captainPlayerId"),"đội trưởng");
                    List<LineupSubmissionItem> items=new ArrayList<>();
                    for(var e:req.getParameterMap().entrySet())if(e.getKey().startsWith("selection_")){
                        long pid=requirePositiveLong(e.getKey().substring(10),"cầu thủ");
                        if(e.getValue().length!=1)throw new IllegalArgumentException("Trùng lựa chọn cầu thủ.");
                        String selection=e.getValue()[0];if(!"none".equals(selection))items.add(new LineupSubmissionItem(pid,selection,pid==captain));
                    }
                    if(items.isEmpty()&&req.getParameterValues("playerId")!=null){
                        var ids=req.getParameterValues("playerId");var selections=req.getParameterValues("selectionType");
                        if(selections==null||ids.length!=selections.length)throw new IllegalArgumentException("Đội hình không hợp lệ.");
                        for(int i=0;i<ids.length;i++){long pid=requirePositiveLong(ids[i],"cầu thủ");items.add(new LineupSubmissionItem(pid,selections[i],pid==captain));}
                    }
                    service.submitLineup(a,mid,tid,items);
                }else service.approveLineup(a,mid,tid);
                checkSuspensions(mid,tid);return mid;
            });
            redirect(req,res,"/manage/teams/lineups?matchId="+mid+"&teamId="+tid+"&saved=1");
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
}
