package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.goalazo.dao.teams.JdbcMatchLineupDao;
import vn.goalazo.dao.teams.JdbcPlayerDao;
import vn.goalazo.dao.teams.JdbcTeamDao;
import vn.goalazo.model.teams.LineupSubmissionItem;
import vn.goalazo.model.teams.MatchLineupEntry;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.TeamsActor;
import vn.goalazo.service.teams.MatchLineupService;
import vn.goalazo.service.teams.PlayerService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Management controller for MOD-03-04 (match lineup submission and approval).
 */
@WebServlet("/manage/teams/lineups")
public final class LineupManageServlet extends HttpServlet {
    private final PlayerService playerService;
    private final MatchLineupService lineupService;

    public LineupManageServlet() {
        JdbcTeamDao teamDao = new JdbcTeamDao();
        JdbcPlayerDao playerDao = new JdbcPlayerDao();
        JdbcMatchLineupDao lineupDao = new JdbcMatchLineupDao();
        this.playerService = new PlayerService(teamDao, playerDao);
        this.lineupService = new MatchLineupService(teamDao, playerDao, lineupDao);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pagePath", "/teams");
        req.setAttribute("scoped", false);
        req.setAttribute("title", "Đăng ký đội hình trận đấu");
        try {
            TeamsActor actor = TeamsRequestSupport.resolveActor(req);
            long matchId = TeamsRequestSupport.requirePositiveLong(req.getParameter("matchId"), "trận đấu");
            long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
            var page=lineupService.viewForManage(actor,matchId,teamId);
            List<Player> roster=page.roster();
            List<MatchLineupEntry> lineup=page.lineup();
            req.setAttribute("canSubmitLineup",page.canSubmit());
            req.setAttribute("canApproveLineup",page.canApprove());
            req.setAttribute("matchId", matchId);
            req.setAttribute("teamId", teamId);
            req.setAttribute("roster", roster);
            req.setAttribute("lineup", lineup);
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-lineup.jsp").forward(req, resp);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage lineup query failed; SQLState=" + e.getSQLState());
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
            long matchId = TeamsRequestSupport.requirePositiveLong(req.getParameter("matchId"), "trận đấu");
            long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
            switch (action) {
                case "submit_lineup" -> {
                    String[] playerIds = req.getParameterValues("playerId");
                    String[] selectionTypes = req.getParameterValues("selectionType");
                    long captainId = TeamsRequestSupport.requirePositiveLong(req.getParameter("captainPlayerId"), "đội trưởng");
                    if (playerIds == null || selectionTypes == null || playerIds.length != selectionTypes.length) {
                        throw new IllegalArgumentException("Dữ liệu danh sách cầu thủ đăng ký đội hình không hợp lệ.");
                    }
                    List<LineupSubmissionItem> items = new ArrayList<>(playerIds.length);
                    for (int i = 0; i < playerIds.length; i++) {
                        long pid = TeamsRequestSupport.requirePositiveLong(playerIds[i], "cầu thủ");
                        if (!"omit".equals(selectionTypes[i])) items.add(new LineupSubmissionItem(pid, selectionTypes[i], pid == captainId));
                    }
                    lineupService.submitLineup(actor, matchId, teamId, items);
                }
                case "approve_lineup" -> lineupService.approveLineup(actor, matchId, teamId);
                default -> throw new IllegalArgumentException("Thao tác không được hỗ trợ: " + action);
            }
            resp.sendRedirect(req.getContextPath() + "/manage/teams/lineups?matchId=" + matchId + "&teamId=" + teamId);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage lineup action failed; SQLState=" + e.getSQLState());
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Không thể cập nhật đội hình trận đấu.");
        }
    }
}
