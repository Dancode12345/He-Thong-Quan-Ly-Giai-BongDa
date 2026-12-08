package vn.goalazo.service.teams;

import vn.goalazo.dao.teams.PlayerRepository;
import vn.goalazo.dao.teams.TeamRepository;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Set;

/**
 * Business service for MOD-03-01 (player registration & position)
 * and MOD-03-03 (jersey number management 1..99, unique per team).
 */
public final class PlayerService {
    public static final int MIN_JERSEY = 1;
    public static final int MAX_JERSEY = 99;
    private static final int MIN_AGE = 10;
    private static final int MAX_AGE = 65;
    private static final Set<String> VALID_POSITIONS = Set.of(
        Player.POS_GK, Player.POS_DF, Player.POS_MF, Player.POS_FW
    );

    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;

    public PlayerService(TeamRepository teamRepo, PlayerRepository playerRepo) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
    }

    /** MOD-03-01: Register a new player in a team. Starts with eligible = false until documents are verified. */
    public Player registerPlayer(TeamsActor actor, long teamId, String fullName, LocalDate birthDate,
                                 String position, Integer jerseyNumber) throws SQLException {
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        ensureRegistrationEditable(actor, season);

        if(playerRepo.findByTeam(teamId,false).size()>=season.getRosterLimit())throw new IllegalStateException("Đội đã đủ giới hạn cầu thủ.");
        String cleanName = TeamService.requireText(fullName, "Họ tên cầu thủ", 150);
        String cleanPos = validatePosition(position);
        validateBirthDate(birthDate);
        validateJerseyIfPresent(teamId, jerseyNumber, null);

        Player player = new Player(0L, teamId, cleanName, birthDate, cleanPos, jerseyNumber, false, null);
        long id = playerRepo.insert(player);
        player.setPlayerId(id);
        return player;
    }

    /** MOD-03-01: Update player profile and position. */
    public Player updatePlayer(TeamsActor actor, long playerId, String fullName, LocalDate birthDate,
                               String position, Integer jerseyNumber) throws SQLException {
        Player player = requirePlayer(playerId);
        Team team = requireTeam(player.getTeamId());
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        ensureRegistrationEditable(actor, season);

        String cleanName = TeamService.requireText(fullName, "Họ tên cầu thủ", 150);
        String cleanPos = validatePosition(position);
        validateBirthDate(birthDate);
        validateJerseyIfPresent(player.getTeamId(), jerseyNumber, playerId);

        player.setFullName(cleanName);
        player.setBirthDate(birthDate);
        player.setPosition(cleanPos);
        player.setJerseyNumber(jerseyNumber);
        playerRepo.update(player);
        return player;
    }

    /** MOD-03-01: Remove a player from team roster (before registration closes for coaches). */
    public void deletePlayer(TeamsActor actor, long playerId) throws SQLException {
        Player player = requirePlayer(playerId);
        Team team = requireTeam(player.getTeamId());
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        ensureRegistrationEditable(actor, season);
        playerRepo.delete(playerId);
    }

    /** MOD-03-03: Assign or update jersey number (1..99, unique within team). */
    public Player assignJerseyNumber(TeamsActor actor, long playerId, Integer jerseyNumber) throws SQLException {
        Player player = requirePlayer(playerId);
        Team team = requireTeam(player.getTeamId());
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        ensureRegistrationEditable(actor, season);

        if (jerseyNumber == null) {
            throw new IllegalArgumentException("Số áo phải nằm trong khoảng từ 1 đến 99.");
        }
        validateJerseyIfPresent(player.getTeamId(), jerseyNumber, playerId);
        playerRepo.updateJerseyNumber(playerId, jerseyNumber);
        player.setJerseyNumber(jerseyNumber);
        return player;
    }

    /** MOD-03-03: Atomically swap jersey numbers between two players of the same team. */
    public void swapJerseyNumbers(TeamsActor actor, long teamId, long playerAId, long playerBId) throws SQLException {
        if (playerAId == playerBId) {
            throw new IllegalArgumentException("Cần chọn hai cầu thủ khác nhau để đổi số áo.");
        }
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        ensureRegistrationEditable(actor, season);

        Player playerA = requirePlayer(playerAId);
        Player playerB = requirePlayer(playerBId);
        if (playerA.getTeamId() != teamId || playerB.getTeamId() != teamId) {
            throw new IllegalArgumentException("Cả hai cầu thủ phải thuộc cùng đội bóng này.");
        }
        playerRepo.swapJerseyNumbers(teamId, playerAId, playerA.getJerseyNumber(), playerBId, playerB.getJerseyNumber());
    }

    /** Public read: official eligible players of an approved team. */
    public List<Player> listPublicOfficialPlayers(long teamId) throws SQLException {
        Team team = requireTeam(teamId);
        if (!Team.STATUS_APPROVED.equals(team.getStatus())) {
            throw new IllegalArgumentException("Đội bóng chưa được công bố chính thức.");
        }
        return playerRepo.findByTeam(teamId, true);
    }

    /** Management read: full roster of a team for coach/BTC. */
    public List<Player> listTeamPlayersForManage(TeamsActor actor, long teamId) throws SQLException {
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);
        return playerRepo.findByTeam(teamId, false);
    }

    private void ensureRegistrationEditable(TeamsActor actor, SeasonRegistrationInfo season) {
        TeamService.requireRosterEditable(actor,season);
    }

    private void validateJerseyIfPresent(long teamId, Integer jerseyNumber, Long excludePlayerId) throws SQLException {
        if (jerseyNumber == null) {
            return;
        }
        if (jerseyNumber < MIN_JERSEY || jerseyNumber > MAX_JERSEY) {
            throw new IllegalArgumentException("Số áo không hợp lệ (chỉ chấp nhận từ 1 đến 99).");
        }
        if (playerRepo.existsJerseyInTeam(teamId, jerseyNumber, excludePlayerId)) {
            throw new IllegalArgumentException("Số áo " + jerseyNumber + " đã được sử dụng trong đội bóng này.");
        }
    }

    static String validatePosition(String position) {
        if (position == null || position.isBlank()) {
            throw new IllegalArgumentException("Vị trí thi đấu không được để trống (GK, DF, MF, FW).");
        }
        String upper = position.trim().toUpperCase(java.util.Locale.ROOT);
        if (!VALID_POSITIONS.contains(upper)) {
            throw new IllegalArgumentException("Vị trí thi đấu không hợp lệ (chỉ chấp nhận GK, DF, MF, FW).");
        }
        return upper;
    }

    static void validateBirthDate(LocalDate birthDate) {
        if (birthDate == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        if (birthDate.isAfter(today)) {
            throw new IllegalArgumentException("Ngày sinh không được ở tương lai.");
        }
        int age = Period.between(birthDate, today).getYears();
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException("Tuổi cầu thủ phải nằm trong khoảng " + MIN_AGE + " đến " + MAX_AGE + " tuổi.");
        }
    }

    private Player requirePlayer(long playerId) throws SQLException {
        if (playerId <= 0) {
            throw new IllegalArgumentException("Mã cầu thủ không hợp lệ.");
        }
        return playerRepo.findById(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cầu thủ."));
    }

    private Team requireTeam(long teamId) throws SQLException {
        if (teamId <= 0) {
            throw new IllegalArgumentException("Mã đội bóng không hợp lệ.");
        }
        return teamRepo.findById(teamId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đội bóng."));
    }

    private SeasonRegistrationInfo requireSeason(long seasonId) throws SQLException {
        return teamRepo.findSeasonInfo(seasonId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mùa giải."));
    }
}
