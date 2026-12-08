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

@WebServlet("/manage/teams/players")
public final class PlayerManageServlet extends HttpServlet {
    private final PlayerService players=new PlayerService(new JdbcTeamDao(),new JdbcPlayerDao());
    private final PlayerDocumentService docs=new PlayerDocumentService(new JdbcTeamDao(),new JdbcPlayerDao(),new JdbcPlayerDocumentDao());
    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            long tid=requirePositiveLong(req.getParameter("teamId"),"đội bóng");Team team=team(tid);long sid=team.getSeasonId();var a=manager(viewer(req),sid);var s=season(sid);
            List<Player> roster=players.listTeamPlayersForManage(a,tid);
            Map<Long,List<PlayerDocument>> map=new HashMap<>();for(var p:roster)map.put(p.getPlayerId(),docs.listDocumentsForManage(a,p.getPlayerId()));
            req.setAttribute("teamId",tid);req.setAttribute("team",team);req.setAttribute("seasonId",sid);req.setAttribute("players",roster);req.setAttribute("docsByPlayer",map);
            req.setAttribute("organizer",a.isOrganizer());req.setAttribute("rosterEditable",s.isRosterEditable()&&(a.isOrganizer()||!s.isRegistrationClosed()));
            req.setAttribute("title","Quản lý cầu thủ & hồ sơ");req.setAttribute("pagePath","/manage/teams/players");req.setAttribute("scoped",false);
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-players.jsp").forward(req,res);
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res)throws ServletException,IOException{
        try{
            viewer(req);String action=req.getParameter("action");if(action==null)throw new IllegalArgumentException("Thiếu thao tác.");
            long tid=requirePositiveLong(req.getParameter("teamId"),"đội bóng");long sid=team(tid).getSeasonId();
            write(req,sid,action,"teams",v->{
                team(tid,sid);var a=manager(v,sid);
                players.listTeamPlayersForManage(a,tid);
                switch(action){
                    case "register_player"->players.registerPlayer(a,tid,req.getParameter("fullName"),optionalDate(req.getParameter("birthDate"),"ngày sinh"),req.getParameter("position"),optionalInt(req.getParameter("jerseyNumber"),"số áo"));
                    case "update_player"->players.updatePlayer(a,player(requirePositiveLong(req.getParameter("playerId"),"cầu thủ"),tid),req.getParameter("fullName"),optionalDate(req.getParameter("birthDate"),"ngày sinh"),req.getParameter("position"),optionalInt(req.getParameter("jerseyNumber"),"số áo"));
                    case "delete_player"->players.deletePlayer(a,player(requirePositiveLong(req.getParameter("playerId"),"cầu thủ"),tid));
                    case "assign_jersey"->players.assignJerseyNumber(a,player(requirePositiveLong(req.getParameter("playerId"),"cầu thủ"),tid),optionalInt(req.getParameter("jerseyNumber"),"số áo"));
                    case "swap_jersey"->players.swapJerseyNumbers(a,tid,requirePositiveLong(req.getParameter("playerAId"),"cầu thủ A"),requirePositiveLong(req.getParameter("playerBId"),"cầu thủ B"));
                    case "submit_document"->docs.submitDocument(a,player(requirePositiveLong(req.getParameter("playerId"),"cầu thủ"),tid),req.getParameter("docType"),req.getParameter("privateFileKey"));
                    case "verify_document"->docs.verifyDocument(a,document(requirePositiveLong(req.getParameter("documentId"),"giấy tờ"),tid),req.getParameter("verifyStatus"));
                    default->throw new IllegalArgumentException("Thao tác không hợp lệ.");
                }return tid;
            });
            redirect(req,res,"/manage/teams/players?teamId="+tid+"&saved=1");
        }catch(SecurityException|IllegalArgumentException|IllegalStateException|SQLException e){fail(req,res,e);}
    }
}
