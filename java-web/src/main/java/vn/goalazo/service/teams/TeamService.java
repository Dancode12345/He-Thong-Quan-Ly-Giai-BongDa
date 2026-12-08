package vn.goalazo.service.teams;

import vn.goalazo.dao.teams.PlayerRepository;
import vn.goalazo.dao.teams.TeamRepository;
import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Business service for MOD-02-01 (team registration), MOD-02-02 (review/revision),
 * MOD-02-03 (club profile, kits, staff) and MOD-02-04 (close registration & official list).
 */
public final class TeamService {
    private static final Set<String> ALLOWED_TEAM_STATUSES = Set.of(
        Team.STATUS_PENDING, Team.STATUS_APPROVED, Team.STATUS_REJECTED
    );
    private static final Set<String> CLOSED_SEASON_STATUSES = Set.of("finished", "cancelled");

    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;

    public TeamService(TeamRepository teamRepo, PlayerRepository playerRepo) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
    }

    /** MOD-02-01: Register a new team in a season (default status = pending). */
    public Team registerTeam(TeamsActor actor, long seasonId, String name, String shortName, String city,
                             String homeColor, String awayColor, String coachName, String managementJson) throws SQLException {
        TeamsAuthorization.requireAuthenticated(actor);
        if (!actor.isCoach() && !actor.isOrganizer()) {
            throw new SecurityException("Tài khoản không có quyền đăng ký đội bóng.");
        }

        SeasonRegistrationInfo season = requireSeason(seasonId);
        if (!actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())) {
            throw new SecurityException("Tài khoản không thuộc phạm vi mùa giải này.");
        }
        if (season.isRegistrationClosed() || !season.isRosterEditable()) {
            throw new IllegalStateException("Mùa giải đã đóng đăng ký đội bóng.");
        }

        if(teamRepo.findBySeason(seasonId,null).size()>=128)throw new IllegalStateException("Danh sách đội đã đầy (128 đội).");
        String cleanName = requireText(name, "Tên đội bóng", 150);
        String cleanShort = optionalText(shortName, "Mã/tên viết tắt", 40);
        String cleanCity = optionalText(city, "Địa phương", 120);
        String cleanHome = optionalText(homeColor, "Màu áo sân nhà", 50);
        String cleanAway = optionalText(awayColor, "Màu áo sân khách", 50);
        String cleanCoach = optionalText(coachName, "HLV trưởng", 150);
        String cleanMgmt = validateOptionalJson(managementJson);
        validateKitColors(cleanHome, cleanAway);

        if (teamRepo.existsNameInSeason(seasonId, cleanName, null)) {
            throw new IllegalArgumentException("Tên đội bóng đã tồn tại trong mùa giải này.");
        }

        Long coachUserId = actor.isCoach() ? actor.getUserId() : null;
        Team team = new Team(
            0L, seasonId, null, null, coachUserId,
            cleanName, cleanShort, cleanCity, null,
            cleanHome, cleanAway, cleanCoach, cleanMgmt,
            Team.STATUS_PENDING, null
        );
        long id = teamRepo.insert(team);
        team.setTeamId(id);
        return team;
    }

    /** MOD-02-02: Review team application (approved, rejected, or pending with revision note). */
    public Team reviewTeam(TeamsActor actor, long teamId, String newStatus, String reviewNote) throws SQLException {
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireOrganizerInSeason(actor, season);
        requireRosterEditable(actor,season);

        if (newStatus == null || !ALLOWED_TEAM_STATUSES.contains(newStatus)) {
            throw new IllegalArgumentException("Trạng thái duyệt không hợp lệ (chỉ chấp nhận pending, approved, rejected).");
        }
        String cleanNote = optionalText(reviewNote,"Ghi chú duyệt",2000);
        if (cleanNote != null && cleanNote.isEmpty()) {
            cleanNote = null;
        }
        if ((Team.STATUS_REJECTED.equals(newStatus) || Team.STATUS_PENDING.equals(newStatus)) && cleanNote == null) {
            throw new IllegalArgumentException("Vui lòng nhập ghi chú lý do khi từ chối hoặc yêu cầu bổ sung hồ sơ.");
        }

        teamRepo.updateReviewStatus(teamId, newStatus, cleanNote);
        team.setStatus(newStatus);
        team.setReviewNote(cleanNote);
        return team;
    }

    /** MOD-02-03: Update club profile, home/away kits, coach name and management staff JSON. */
    public Team updateClubProfile(TeamsActor actor, long teamId, String shortName, String city,
                                  String homeColor, String awayColor, String coachName, String managementJson) throws SQLException {
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(team.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);

        requireRosterEditable(actor,season);

        String cleanShort = optionalText(shortName, "Mã/tên viết tắt", 40);
        String cleanCity = optionalText(city, "Địa phương", 120);
        String cleanHome = optionalText(homeColor, "Màu áo sân nhà", 50);
        String cleanAway = optionalText(awayColor, "Màu áo sân khách", 50);
        String cleanCoach = optionalText(coachName, "HLV trưởng", 150);
        String cleanMgmt = validateOptionalJson(managementJson);
        validateKitColors(cleanHome, cleanAway);

        teamRepo.updateClubProfile(teamId, cleanShort, cleanCity, cleanHome, cleanAway, cleanCoach, cleanMgmt);
        team.setShortName(cleanShort);
        team.setCity(cleanCity);
        team.setHomeColor(cleanHome);
        team.setAwayColor(cleanAway);
        team.setCoachName(cleanCoach);
        team.setManagementJson(cleanMgmt);
        return team;
    }

    /**
     * MOD-02-04: Close season registration after verifying at least 2 approved teams exist
     * and every approved team has at least players_per_side eligible players with jersey numbers.
     */
    public List<Team> closeSeasonRegistration(TeamsActor actor, long seasonId) throws SQLException {
        SeasonRegistrationInfo season = requireSeason(seasonId);
        TeamsAuthorization.requireOrganizerInSeason(actor, season);

        requireRosterEditable(actor,season);
        if (!teamRepo.findBySeason(seasonId,Team.STATUS_PENDING).isEmpty())throw new IllegalStateException("Còn đội chờ duyệt hoặc bổ sung hồ sơ.");
        List<Team> approvedTeams = teamRepo.findBySeason(seasonId, Team.STATUS_APPROVED);
        if (approvedTeams.size() < 2) {
            throw new IllegalStateException("Cần ít nhất 2 đội bóng đã duyệt trước khi chốt danh sách đăng ký.");
        }

        List<String> incompleteTeams = new ArrayList<>();
        int requiredPlayers = season.getPlayersPerSide();
        for (Team team : approvedTeams) {
            int eligibleCount = playerRepo.countEligibleWithJersey(team.getTeamId());
            if (eligibleCount < requiredPlayers) {
                incompleteTeams.add(team.getName() + " (" + eligibleCount + "/" + requiredPlayers + ")");
            }
        }
        if (!incompleteTeams.isEmpty()) {
            throw new IllegalStateException("Không thể chốt đăng ký vì các đội sau chưa đủ cầu thủ hợp lệ có số áo: "
                + String.join(", ", incompleteTeams));
        }

        teamRepo.setSeasonRegistrationClosed(seasonId, true);
        return approvedTeams;
    }

    /** MOD-02-04: Reopen registration only while season is still in draft status. */
    public void reopenSeasonRegistration(TeamsActor actor, long seasonId) throws SQLException {
        SeasonRegistrationInfo season = requireSeason(seasonId);
        TeamsAuthorization.requireOrganizerInSeason(actor, season);
        if (!season.isRosterEditable())throw new IllegalStateException("Không thể mở lại đăng ký sau khi lập lịch hoặc giải bắt đầu.");
        teamRepo.setSeasonRegistrationClosed(seasonId, false);
    }

    /** Public read: official approved teams in a season. */
    public List<Team> getOfficialTeams(long seasonId) throws SQLException {
        return teamRepo.findBySeason(seasonId, Team.STATUS_APPROVED);
    }

    /** Management read: all teams in a season (for BTC review). */
    public List<Team> getSeasonTeamsForManage(TeamsActor actor, long seasonId) throws SQLException {
        SeasonRegistrationInfo season = requireSeason(seasonId);
        TeamsAuthorization.requireAuthenticated(actor);
        if (!actor.hasSeasonScope(seasonId,season.getCompetitionId())||(!actor.isOrganizer()&&!actor.isCoach()))throw new SecurityException("Không có quyền quản lý đội bóng trong mùa này.");
        List<Team> all=teamRepo.findBySeason(seasonId,null);
        return actor.isOrganizer()?all:all.stream().filter(team->team.getCoachUserId()!=null&&team.getCoachUserId()==actor.getUserId()).toList();
    }

    /** Public read: approved team detail only; hides pending/rejected teams and review notes. */
    public Team getPublicApprovedTeam(long teamId) throws SQLException {
        Team team = requireTeam(teamId);
        if (!Team.STATUS_APPROVED.equals(team.getStatus())) {
            throw new IllegalArgumentException("Đội bóng chưa được công bố chính thức.");
        }
        team.setReviewNote(null);
        return team;
    }

    private SeasonRegistrationInfo requireSeason(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("Mã mùa giải không hợp lệ.");
        }
        return teamRepo.findSeasonInfo(seasonId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy mùa giải."));
    }

    private Team requireTeam(long teamId) throws SQLException {
        if (teamId <= 0) {
            throw new IllegalArgumentException("Mã đội bóng không hợp lệ.");
        }
        return teamRepo.findById(teamId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đội bóng."));
    }

    static void requireRosterEditable(TeamsActor actor,SeasonRegistrationInfo season){
        if(!season.isRosterEditable()||(!actor.isOrganizer()&&season.isRegistrationClosed()))
            throw new IllegalStateException("Hồ sơ đã khóa theo vòng đời giải đấu.");
    }

    static String requireText(String raw, String fieldLabel, int maxLen) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " không được để trống.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLen) {
            throw new IllegalArgumentException(fieldLabel + " vượt quá " + maxLen + " ký tự.");
        }
        return trimmed;
    }

    static String optionalText(String raw, String fieldLabel, int maxLen) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > maxLen) {
            throw new IllegalArgumentException(fieldLabel + " vượt quá " + maxLen + " ký tự.");
        }
        return trimmed;
    }

    static void validateKitColors(String homeColor, String awayColor) {
        if (homeColor != null && awayColor != null && homeColor.equalsIgnoreCase(awayColor)) {
            throw new IllegalArgumentException("Màu áo sân nhà và sân khách không được trùng nhau.");
        }
    }

    static String validateOptionalJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if(trimmed.length()>4000)throw new IllegalArgumentException("Thông tin ban huấn luyện tối đa 4000 ký tự.");
        boolean objectLike = trimmed.startsWith("{") && trimmed.endsWith("}");
        boolean arrayLike = trimmed.startsWith("[") && trimmed.endsWith("]");
        if (!objectLike && !arrayLike) {
            throw new IllegalArgumentException("Thông tin Ban huấn luyện (management_json) phải là JSON object hoặc array hợp lệ.");
        }
        return trimmed;
    }
}
