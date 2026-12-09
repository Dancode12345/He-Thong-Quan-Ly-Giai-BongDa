package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.goalazo.dao.teams.JdbcPlayerDao;
import vn.goalazo.dao.teams.JdbcTeamDao;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;
import vn.goalazo.service.TeamLogos;
import vn.goalazo.service.teams.TeamService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Management controller for MOD-02-01 (register), MOD-02-02 (review/revision),
 * MOD-02-03 (club profile/kits/staff) and MOD-02-04 (close registration & official roster).
 * Protected under /manage/teams (FoundationFilter keeps it locked until auth/CSRF is integrated).
 */
@WebServlet("/manage/teams")
public final class TeamManageServlet extends HttpServlet {
    private final TeamService teamService;

    public TeamManageServlet() {
        this(new TeamService(new JdbcTeamDao(), new JdbcPlayerDao()));
    }

    TeamManageServlet(TeamService teamService) {
        this.teamService = teamService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("teamLogos", TeamLogos.BY_CODE);
        req.setAttribute("pagePath", "/teams");
        req.setAttribute("scoped", false);
        req.setAttribute("title", "Quản lý đội bóng");
        try {
            TeamsActor actor = TeamsRequestSupport.resolveActor(req);
            long seasonId = TeamsRequestSupport.requirePositiveLong(req.getParameter("season"), "mùa giải");
            List<Team> teams = teamService.getSeasonTeamsForManage(actor, seasonId);
            req.setAttribute("selectedSeason", seasonId);
            req.setAttribute("teams", teams);
            req.setAttribute("teamOrganizer", actor.isOrganizer());
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-teams.jsp").forward(req, resp);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage teams query failed; SQLState=" + e.getSQLState());
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Lỗi kết nối cơ sở dữ liệu.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        try {
            TeamsActor actor = TeamsRequestSupport.resolveActor(req);
            if (action == null || action.isBlank()) {
                throw new IllegalArgumentException("Thiếu tham số action.");
            }
            long seasonId = TeamsRequestSupport.requirePositiveLong(req.getParameter("seasonId"), "mùa giải");
            switch (action) {
                case "register" -> teamService.registerTeam(
                    actor, seasonId,
                    req.getParameter("name"), req.getParameter("shortName"),
                    req.getParameter("city"), req.getParameter("homeColor"),
                    req.getParameter("awayColor"), req.getParameter("coachName"),
                    req.getParameter("managementJson")
                );
                case "review" -> {
                    long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
                    teamService.reviewTeam(actor, teamId, req.getParameter("status"), req.getParameter("reviewNote"));
                }
                case "update_profile" -> {
                    long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
                    teamService.updateClubProfile(
                        actor, teamId,
                        req.getParameter("shortName"), req.getParameter("city"),
                        req.getParameter("homeColor"), req.getParameter("awayColor"),
                        req.getParameter("coachName"), req.getParameter("managementJson")
                    );
                }
                case "close_registration" -> teamService.closeSeasonRegistration(actor, seasonId);
                case "reopen_registration" -> teamService.reopenSeasonRegistration(actor, seasonId);
                default -> throw new IllegalArgumentException("Thao tác không được hỗ trợ: " + action);
            }
            resp.sendRedirect(req.getContextPath() + "/manage/teams?season=" + seasonId);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage teams action failed; SQLState=" + e.getSQLState());
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Không thể cập nhật dữ liệu đội bóng.");
        }
    }
}
