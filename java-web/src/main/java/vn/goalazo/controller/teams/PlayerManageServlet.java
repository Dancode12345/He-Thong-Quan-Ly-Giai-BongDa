package vn.goalazo.controller.teams;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.goalazo.dao.teams.JdbcPlayerDao;
import vn.goalazo.dao.teams.JdbcPlayerDocumentDao;
import vn.goalazo.dao.teams.JdbcTeamDao;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.PlayerDocument;
import vn.goalazo.model.teams.TeamsActor;
import vn.goalazo.service.teams.PlayerDocumentService;
import vn.goalazo.service.teams.PlayerService;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Management controller for MOD-03-01 (players & positions),
 * MOD-03-02 (identity/medical/insurance document checks), and MOD-03-03 (jersey numbers 1..99).
 */
@WebServlet("/manage/teams/players")
public final class PlayerManageServlet extends HttpServlet {
    private final PlayerService playerService;
    private final PlayerDocumentService documentService;

    public PlayerManageServlet() {
        JdbcTeamDao teamDao = new JdbcTeamDao();
        JdbcPlayerDao playerDao = new JdbcPlayerDao();
        JdbcPlayerDocumentDao docDao = new JdbcPlayerDocumentDao();
        this.playerService = new PlayerService(teamDao, playerDao);
        this.documentService = new PlayerDocumentService(teamDao, playerDao, docDao);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("pagePath", "/teams");
        req.setAttribute("scoped", false);
        req.setAttribute("title", "Quản lý cầu thủ & hồ sơ");
        try {
            TeamsActor actor = TeamsRequestSupport.resolveActor(req);
            long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
            List<Player> players = playerService.listTeamPlayersForManage(actor, teamId);
            Map<Long, List<PlayerDocument>> docsByPlayer = new HashMap<>();
            for (Player p : players) {
                docsByPlayer.put(p.getPlayerId(), documentService.listDocumentsForManage(actor, p.getPlayerId()));
            }
            req.setAttribute("teamId", teamId);
            req.setAttribute("players", players);
            req.setAttribute("teamOrganizer", actor.isOrganizer());
            req.setAttribute("docsByPlayer", docsByPlayer);
            req.getRequestDispatcher("/WEB-INF/views/teams/manage-players.jsp").forward(req, resp);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage players query failed; SQLState=" + e.getSQLState());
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
            long teamId = TeamsRequestSupport.requirePositiveLong(req.getParameter("teamId"), "đội bóng");
            switch (action) {
                case "register_player" -> {
                    LocalDate birthDate = TeamsRequestSupport.optionalDate(req.getParameter("birthDate"), "ngày sinh");
                    Integer jersey = TeamsRequestSupport.optionalInt(req.getParameter("jerseyNumber"), "số áo");
                    playerService.registerPlayer(actor, teamId, req.getParameter("fullName"), birthDate,
                        req.getParameter("position"), jersey);
                }
                case "update_player" -> {
                    long playerId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerId"), "cầu thủ");
                    LocalDate birthDate = TeamsRequestSupport.optionalDate(req.getParameter("birthDate"), "ngày sinh");
                    Integer jersey = TeamsRequestSupport.optionalInt(req.getParameter("jerseyNumber"), "số áo");
                    playerService.updatePlayer(actor, playerId, req.getParameter("fullName"), birthDate,
                        req.getParameter("position"), jersey);
                }
                case "delete_player" -> {
                    long playerId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerId"), "cầu thủ");
                    playerService.deletePlayer(actor, playerId);
                }
                case "assign_jersey" -> {
                    long playerId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerId"), "cầu thủ");
                    Integer jersey = TeamsRequestSupport.optionalInt(req.getParameter("jerseyNumber"), "số áo");
                    playerService.assignJerseyNumber(actor, playerId, jersey);
                }
                case "swap_jersey" -> {
                    long playerAId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerAId"), "cầu thủ A");
                    long playerBId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerBId"), "cầu thủ B");
                    playerService.swapJerseyNumbers(actor, teamId, playerAId, playerBId);
                }
                case "submit_document" -> {
                    long playerId = TeamsRequestSupport.requirePositiveLong(req.getParameter("playerId"), "cầu thủ");
                    documentService.submitDocument(actor, playerId, req.getParameter("docType"),
                        req.getParameter("privateFileKey"));
                }
                case "verify_document" -> {
                    long docId = TeamsRequestSupport.requirePositiveLong(req.getParameter("documentId"), "giấy tờ");
                    documentService.verifyDocument(actor, docId, req.getParameter("verifyStatus"));
                }
                default -> throw new IllegalArgumentException("Thao tác không được hỗ trợ: " + action);
            }
            resp.sendRedirect(req.getContextPath() + "/manage/teams/players?teamId=" + teamId);
        } catch (SecurityException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (IllegalArgumentException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_CONFLICT, e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Manage players action failed; SQLState=" + e.getSQLState());
            TeamsRequestSupport.forwardError(req, resp, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Không thể cập nhật dữ liệu cầu thủ.");
        }
    }
}
