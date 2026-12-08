package vn.goalazo.service.teams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.teams.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

final class MatchLineupServiceTest {
    private InMemoryTeamsRepos repos;
    private MatchLineupService lineupService;
    private TeamsActor admin;
    private TeamsActor coachA;
    private TeamsActor coachB;
    private TeamsActor assignedRef;
    private TeamsActor otherRef;
    private long teamAId;
    private long teamBId;
    private final List<Long> teamAPlayers = new ArrayList<>();
    private long ineligiblePlayerId;
    private long teamBPlayerId;

    @BeforeEach
    void setUp() throws Exception {
        repos = new InMemoryTeamsRepos();
        repos.addSeason(new SeasonRegistrationInfo(1L, 10L, "Giải 5 người", 5, "ongoing", true));
        lineupService = new MatchLineupService(repos.teamRepo, repos.playerRepo, repos.lineupRepo);

        admin = new TeamsActor(100L, TeamsActor.ROLE_ADMIN, 10L, 1L);
        coachA = new TeamsActor(201L, TeamsActor.ROLE_COACH, 10L, 1L);
        coachB = new TeamsActor(202L, TeamsActor.ROLE_COACH, 10L, 1L);
        assignedRef = new TeamsActor(301L, TeamsActor.ROLE_REFEREE, 10L, 1L);
        otherRef = new TeamsActor(302L, TeamsActor.ROLE_REFEREE, 10L, 1L);

        Team tA = new Team(0L, 1L, null, "A", coachA.getUserId(), "FC Đội A", "DA", "Nha Trang", null, "#111", "#FFF", "HLV A", null, Team.STATUS_APPROVED, null);
        Team tB = new Team(0L, 1L, null, "A", coachB.getUserId(), "FC Đội B", "DB", "Cam Ranh", null, "#222", "#FFF", "HLV B", null, Team.STATUS_APPROVED, null);
        teamAId = repos.teamRepo.insert(tA);
        teamBId = repos.teamRepo.insert(tB);

        // 6 eligible players for Team A (index 0 is GK, 1..5 are outfield)
        for (int i = 1; i <= 6; i++) {
            String pos = (i == 1) ? Player.POS_GK : (i <= 3 ? Player.POS_DF : Player.POS_FW);
            long pid = repos.playerRepo.insert(new Player(0L, teamAId, "Cầu thủ A" + i, LocalDate.of(2000, 1, i), pos, i, true, null));
            teamAPlayers.add(pid);
        }
        ineligiblePlayerId = repos.playerRepo.insert(new Player(0L, teamAId, "Chưa duyệt hồ sơ", LocalDate.of(2000, 2, 1), Player.POS_MF, 99, false, null));
        teamBPlayerId = repos.playerRepo.insert(new Player(0L, teamBId, "Cầu thủ B1", LocalDate.of(2000, 3, 1), Player.POS_GK, 1, true, null));

        repos.addMatch(new MatchContext(500L, 1L, teamAId, teamBId, "upcoming", Set.of(assignedRef.getUserId())));
        repos.addMatch(new MatchContext(501L, 1L, teamAId, teamBId, "finished", Set.of(assignedRef.getUserId())));
    }

    private List<LineupSubmissionItem> validLineup() {
        return List.of(
            new LineupSubmissionItem(teamAPlayers.get(0), MatchLineupEntry.SELECTION_STARTER, false), // GK
            new LineupSubmissionItem(teamAPlayers.get(1), MatchLineupEntry.SELECTION_STARTER, true),  // Captain
            new LineupSubmissionItem(teamAPlayers.get(2), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(3), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(4), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(5), MatchLineupEntry.SELECTION_SUBSTITUTE, false)
        );
    }

    @Test
    void mod0304_submitAndApproveLineupValidFlow() throws Exception {
        List<MatchLineupEntry> saved = lineupService.submitLineup(coachA, 500L, teamAId, validLineup());
        assertEquals(6, saved.size());
        assertEquals(5, saved.stream().filter(e -> MatchLineupEntry.STATUS_ON_FIELD.equals(e.getMatchStatus())).count());
        assertEquals(1, saved.stream().filter(e -> MatchLineupEntry.STATUS_BENCH.equals(e.getMatchStatus())).count());

        assertThrows(IllegalStateException.class, () -> lineupService.approveLineup(admin,501L,teamAId));
        assertThrows(SecurityException.class, () -> lineupService.getLineupForManage(coachB,500L,teamAId));
        // Unassigned referee cannot approve
        assertThrows(SecurityException.class, () -> lineupService.approveLineup(otherRef, 500L, teamAId));

        // Assigned referee approves
        List<MatchLineupEntry> approved = lineupService.approveLineup(assignedRef, 500L, teamAId);
        assertTrue(approved.stream().allMatch(e -> assignedRef.getUserId() == e.getApprovedBy() && e.getApprovedAt() != null));

        // Coach cannot modify lineup after approval
        assertThrows(IllegalStateException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, validLineup()));
    }

    @Test
    void mod0304_lineupValidationRulesAndAuthorization() {
        // Coach B cannot submit lineup for Team A
        assertThrows(SecurityException.class, () -> lineupService.submitLineup(coachB, 500L, teamAId, validLineup()));

        // Finished match -> rejected
        assertThrows(IllegalStateException.class, () -> lineupService.submitLineup(coachA, 501L, teamAId, validLineup()));

        // Wrong starter count (4 instead of 5)
        List<LineupSubmissionItem> tooFew = validLineup().subList(0, 4);
        assertThrows(IllegalArgumentException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, tooFew));

        // Missing GK among starters
        List<LineupSubmissionItem> noGk = List.of(
            new LineupSubmissionItem(teamAPlayers.get(1), MatchLineupEntry.SELECTION_STARTER, true),
            new LineupSubmissionItem(teamAPlayers.get(2), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(3), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(4), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(5), MatchLineupEntry.SELECTION_STARTER, false)
        );
        assertThrows(IllegalArgumentException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, noGk));

        // Ineligible player in lineup
        List<LineupSubmissionItem> withIneligible = new ArrayList<>(validLineup());
        withIneligible.set(5, new LineupSubmissionItem(ineligiblePlayerId, MatchLineupEntry.SELECTION_SUBSTITUTE, false));
        assertThrows(IllegalArgumentException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, withIneligible));

        // Player from another team
        List<LineupSubmissionItem> withOtherTeamPlayer = new ArrayList<>(validLineup());
        withOtherTeamPlayer.set(5, new LineupSubmissionItem(teamBPlayerId, MatchLineupEntry.SELECTION_SUBSTITUTE, false));
        assertThrows(IllegalArgumentException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, withOtherTeamPlayer));

        // Captain on bench
        List<LineupSubmissionItem> benchCaptain = List.of(
            new LineupSubmissionItem(teamAPlayers.get(0), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(1), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(2), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(3), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(4), MatchLineupEntry.SELECTION_STARTER, false),
            new LineupSubmissionItem(teamAPlayers.get(5), MatchLineupEntry.SELECTION_SUBSTITUTE, true)
        );
        assertThrows(IllegalArgumentException.class, () -> lineupService.submitLineup(coachA, 500L, teamAId, benchCaptain));
    }
}
