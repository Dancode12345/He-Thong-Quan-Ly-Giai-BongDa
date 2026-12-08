package vn.goalazo.service.teams;

import vn.goalazo.dao.teams.MatchLineupRepository;
import vn.goalazo.dao.teams.PlayerRepository;
import vn.goalazo.dao.teams.TeamRepository;
import vn.goalazo.model.teams.*;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Business service for MOD-03-04 (match lineup submission and approval).
 * Validates match/season/team scope, player eligibility, jersey numbers, starter count,
 * goalkeeper presence, and single captain rule.
 */
public final class MatchLineupService {
    private static final Set<String> VALID_SELECTIONS = Set.of(
        MatchLineupEntry.SELECTION_STARTER,
        MatchLineupEntry.SELECTION_SUBSTITUTE
    );

    private final TeamRepository teamRepo;
    private final PlayerRepository playerRepo;
    private final MatchLineupRepository lineupRepo;

    public MatchLineupService(TeamRepository teamRepo, PlayerRepository playerRepo, MatchLineupRepository lineupRepo) {
        this.teamRepo = teamRepo;
        this.playerRepo = playerRepo;
        this.lineupRepo = lineupRepo;
    }

    /** Submit or replace match lineup for a team before the match starts. */
    public List<MatchLineupEntry> submitLineup(TeamsActor actor, long matchId, long teamId,
                                               List<LineupSubmissionItem> items) throws SQLException {
        MatchContext match = requireMatch(matchId);
        Team team = requireTeam(teamId);
        SeasonRegistrationInfo season = requireSeason(match.getSeasonId());
        TeamsAuthorization.requireTeamManager(actor, team, season);

        if (team.getSeasonId() != match.getSeasonId()) {
            throw new IllegalArgumentException("Đội bóng không thuộc cùng mùa giải với trận đấu.");
        }
        if (!match.includesTeam(teamId)) {
            throw new IllegalArgumentException("Đội bóng không tham gia trận đấu này.");
        }
        if (!Team.STATUS_APPROVED.equals(team.getStatus())) {
            throw new IllegalStateException("Chỉ đội bóng đã được duyệt mới được đăng ký đội hình trận.");
        }
        if (!Set.of("scheduled","ongoing").contains(season.getStatus()) || !"upcoming".equals(match.getStatus())) {
            throw new IllegalStateException("Chỉ có thể đăng ký đội hình khi trận đấu chưa diễn ra (upcoming).");
        }
        if (items == null || items.isEmpty() || items.size()>season.getRosterLimit()) {
            throw new IllegalArgumentException("Danh sách đội hình không được để trống.");
        }

        List<MatchLineupEntry> existing = lineupRepo.findByMatchAndTeam(matchId, teamId);
        boolean alreadyApproved = existing.stream().anyMatch(e -> e.getApprovedAt() != null);
        if (alreadyApproved) {
            throw new IllegalStateException("Đội hình đã được phê duyệt, HLV không thể tự chỉnh sửa.");
        }

        Map<Long, Player> rosterById = new HashMap<>();
        for (Player p : playerRepo.findByTeam(teamId, false)) {
            rosterById.put(p.getPlayerId(), p);
        }

        Set<Long> seenPlayers = new HashSet<>();
        int starterCount = 0;
        int starterGkCount = 0;
        int starterCaptainCount = 0;
        List<MatchLineupEntry> prepared = new ArrayList<>(items.size());

        for (LineupSubmissionItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("Dữ liệu cầu thủ trong đội hình không hợp lệ.");
            }
            if (!seenPlayers.add(item.getPlayerId())) {
                throw new IllegalArgumentException("Không được đăng ký trùng cầu thủ trong cùng đội hình trận.");
            }
            if (item.getSelectionType() == null || !VALID_SELECTIONS.contains(item.getSelectionType())) {
                throw new IllegalArgumentException("Loại đăng ký cầu thủ phải là starter hoặc substitute.");
            }
            Player player = rosterById.get(item.getPlayerId());
            if (player == null) {
                throw new IllegalArgumentException("Cầu thủ ID " + item.getPlayerId() + " không thuộc đội bóng này.");
            }
            if (!player.isEligible()) {
                throw new IllegalArgumentException("Cầu thủ " + player.getFullName() + " chưa đủ điều kiện thi đấu (eligible=false).");
            }
            if (player.getJerseyNumber() == null
                    || player.getJerseyNumber() < PlayerService.MIN_JERSEY
                    || player.getJerseyNumber() > PlayerService.MAX_JERSEY) {
                throw new IllegalArgumentException("Cầu thủ " + player.getFullName() + " chưa có số áo hợp lệ (1–99).");
            }

            boolean isStarter = MatchLineupEntry.SELECTION_STARTER.equals(item.getSelectionType());
            if (isStarter) {
                starterCount++;
                if (Player.POS_GK.equals(player.getPosition())) {
                    starterGkCount++;
                }
                if (item.isCaptain()) {
                    starterCaptainCount++;
                }
            } else if (item.isCaptain()) {
                throw new IllegalArgumentException("Đội trưởng phải nằm trong đội hình đá chính (starter).");
            }

            String initialMatchStatus = isStarter
                ? MatchLineupEntry.STATUS_ON_FIELD
                : MatchLineupEntry.STATUS_BENCH;

            prepared.add(new MatchLineupEntry(
                0L, matchId, teamId, player.getPlayerId(),
                player.getFullName(), player.getPosition(), player.getJerseyNumber(),
                item.getSelectionType(), item.isCaptain(), initialMatchStatus,
                null, null
            ));
        }

        if (starterCount != season.getPlayersPerSide()) {
            throw new IllegalArgumentException("Số cầu thủ đá chính phải đúng bằng " + season.getPlayersPerSide()
                + " người theo quy định mùa giải (hiện có " + starterCount + ").");
        }
        if (starterGkCount < 1) {
            throw new IllegalArgumentException("Đội hình đá chính phải có ít nhất 1 thủ môn (GK).");
        }
        if (starterCaptainCount != 1) {
            throw new IllegalArgumentException("Đội hình đá chính phải chọn đúng 1 đội trưởng.");
        }

        lineupRepo.replaceLineup(matchId, teamId, prepared);
        return lineupRepo.findByMatchAndTeam(matchId, teamId);
    }

    /** Approve a submitted lineup (BTC or assigned referee). */
    public List<MatchLineupEntry> approveLineup(TeamsActor actor, long matchId, long teamId) throws SQLException {
        MatchContext match = requireMatch(matchId);
        SeasonRegistrationInfo season = requireSeason(match.getSeasonId());
        TeamsAuthorization.requireLineupApprover(actor, match, season);
        Team team=requireTeam(teamId);
        if(team.getSeasonId()!=match.getSeasonId()||!Team.STATUS_APPROVED.equals(team.getStatus())||
           !Set.of("scheduled","ongoing").contains(season.getStatus())||!"upcoming".equals(match.getStatus()))
            throw new IllegalStateException("Chỉ duyệt đội hình hợp lệ trước khi trận bắt đầu.");

        if (!match.includesTeam(teamId)) {
            throw new IllegalArgumentException("Đội bóng không tham gia trận đấu này.");
        }
        List<MatchLineupEntry> existing = lineupRepo.findByMatchAndTeam(matchId, teamId);
        if (existing.isEmpty()) {
            throw new IllegalStateException("Đội bóng chưa nộp đội hình cho trận đấu này.");
        }
        if(existing.stream().anyMatch(e->e.getApprovedAt()!=null))throw new IllegalStateException("Đội hình đã duyệt.");
        Map<Long,Player> current=new HashMap<>();
        for(Player p:playerRepo.findByTeam(teamId,false))current.put(p.getPlayerId(),p);
        int starters=0,gk=0,captains=0;
        for(MatchLineupEntry e:existing){
            Player p=current.get(e.getPlayerId());
            if(p==null||!p.isEligible()||p.getJerseyNumber()==null||p.getJerseyNumber()<1||p.getJerseyNumber()>99)
                throw new IllegalStateException("Đội hình có cầu thủ không đủ điều kiện.");
            if("starter".equals(e.getSelectionType())){starters++;if("GK".equals(p.getPosition()))gk++;if(e.isCaptain())captains++;}
            else if(e.isCaptain())throw new IllegalStateException("Đội trưởng phải đá chính.");
        }
        if(starters!=season.getPlayersPerSide()||gk<1||captains!=1||existing.size()>season.getRosterLimit())
            throw new IllegalStateException("Đội hình không còn đúng điều lệ.");
        lineupRepo.approveLineup(matchId, teamId, actor.getUserId(), LocalDateTime.now());
        return lineupRepo.findByMatchAndTeam(matchId, teamId);
    }

    public List<MatchLineupEntry> getLineup(long matchId, long teamId) throws SQLException {
        return lineupRepo.findByMatchAndTeam(matchId, teamId);
    }

    public List<MatchLineupEntry> getLineupForManage(TeamsActor actor,long matchId,long teamId)throws SQLException{
        MatchContext match=requireMatch(matchId);Team team=requireTeam(teamId);
        SeasonRegistrationInfo season=requireSeason(match.getSeasonId());
        if(team.getSeasonId()!=match.getSeasonId()||!match.includesTeam(teamId))throw new IllegalArgumentException("Đội không thuộc trận đấu.");
        if(actor!=null&&actor.isReferee())TeamsAuthorization.requireLineupApprover(actor,match,season);
        else TeamsAuthorization.requireTeamManager(actor,team,season);
        return lineupRepo.findByMatchAndTeam(matchId,teamId);
    }

    private MatchContext requireMatch(long matchId) throws SQLException {
        if (matchId <= 0) {
            throw new IllegalArgumentException("Mã trận đấu không hợp lệ.");
        }
        return lineupRepo.findMatchContext(matchId)
            .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy trận đấu."));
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
