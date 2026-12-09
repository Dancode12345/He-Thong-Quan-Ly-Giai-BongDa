package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.goalazo.dao.SeasonDao;
import vn.goalazo.dao.teams.JdbcPlayerDao;
import vn.goalazo.dao.teams.JdbcTeamDao;
import vn.goalazo.model.SeasonOption;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.Team;
import vn.goalazo.service.TeamLogos;
import vn.goalazo.service.teams.PlayerService;
import vn.goalazo.service.teams.TeamService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Public read-only view of an approved team's club profile and official eligible player roster.
 * Never exposes review_note, personal documents, or unapproved teams.
 */
@WebServlet("/teams/detail")
public final class TeamDetailServlet extends HttpServlet {
    private final TeamService teamService;
    private final PlayerService playerService;

    public TeamDetailServlet() {
        JdbcTeamDao teamDao = new JdbcTeamDao();
        JdbcPlayerDao playerDao = new JdbcPlayerDao();
        this.teamService = new TeamService(teamDao, playerDao);
        this.playerService = new PlayerService(teamDao, playerDao);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("teamLogos", TeamLogos.BY_CODE);
        req.setAttribute("pagePath", "/teams");
        req.setAttribute("scoped", false);
        try {
            long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("id"), "mã đội bóng");
            Team team = teamService.getPublicApprovedTeam(teamId);
            List<Player> players = playerService.listPublicOfficialPlayers(teamId);

            List<SeasonOption> seasons = new SeasonDao().findPublic();
            if(seasons.stream().noneMatch(x->x.getId()==team.getSeasonId()))throw new IllegalArgumentException("Mùa giải chưa công bố.");
            req.setAttribute("seasons", seasons);
            req.setAttribute("selectedSeason", team.getSeasonId());
            for (SeasonOption s : seasons) {
                if (s.getId() == team.getSeasonId()) {
                    req.setAttribute("seasonLabel", s.getLabel());
                }
            }
            req.setAttribute("title", team.getName());
            req.setAttribute("team", team);
            req.setAttribute("players", players);
            req.getRequestDispatcher("/WEB-INF/views/teams/detail.jsp").forward(req, resp);
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Team detail query failed; SQLState=" + e.getSQLState());
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Chưa kết nối được SQL Server hoặc chưa khởi tạo schema.");
        }
    }
}
