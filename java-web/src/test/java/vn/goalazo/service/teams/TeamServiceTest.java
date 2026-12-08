package vn.goalazo.service.teams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.teams.Player;
import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class TeamServiceTest {
    private InMemoryTeamsRepos repos;
    private TeamService service;
    private TeamsActor admin;
    private TeamsActor coachA;
    private TeamsActor coachB;
    private TeamsActor otherSeasonAdmin;

    @BeforeEach
    void setUp() {
        repos = new InMemoryTeamsRepos();
        repos.addSeason(new SeasonRegistrationInfo(1L, 10L, "Mùa 2026", 5, "draft", false));
        repos.addSeason(new SeasonRegistrationInfo(2L, 10L, "Mùa 2027", 5, "draft", false));
        service = new TeamService(repos.teamRepo, repos.playerRepo);
        admin = new TeamsActor(100L, TeamsActor.ROLE_ADMIN, 10L, 1L);
        coachA = new TeamsActor(201L, TeamsActor.ROLE_COACH, 10L, 1L);
        coachB = new TeamsActor(202L, TeamsActor.ROLE_COACH, 10L, 1L);
        otherSeasonAdmin = new TeamsActor(101L, TeamsActor.ROLE_ADMIN, 10L, 2L);
    }

    @Test
    void mod0201_registerTeamValidAndDuplicatePerSeason() throws Exception {
        Team t1 = service.registerTeam(coachA, 1L, "FC Phố Biển", "PBNT", "Nha Trang",
            "#17A964", "#FFFFFF", "Nguyễn Văn A", "{\"assistant\":\"Trần B\"}");
        assertTrue(t1.getTeamId() > 0);
        assertEquals(Team.STATUS_PENDING, t1.getStatus());
        assertEquals(coachA.getUserId(), t1.getCoachUserId());

        // Duplicate name (case-insensitive) in same season -> rejected
        assertThrows(IllegalArgumentException.class, () ->
            service.registerTeam(coachB, 1L, "  fc phố biển ", "PBNT2", "Nha Trang", "#000", "#FFF", null, null));

        // Same team name in a DIFFERENT season -> allowed
        Team t2 = service.registerTeam(otherSeasonAdmin, 2L, "FC Phố Biển", "PBNT", "Nha Trang",
            "#17A964", "#FFFFFF", "Nguyễn Văn A", null);
        assertEquals(2L, t2.getSeasonId());
    }

    @Test
    void mod0201_registerTeamAuthorizationAndValidation() {
        // Unauthenticated
        assertThrows(SecurityException.class, () ->
            service.registerTeam(null, 1L, "FC Test", "TST", "Nha Trang", null, null, null, null));
        // Referee cannot register a team
        TeamsActor referee = new TeamsActor(300L, TeamsActor.ROLE_REFEREE, 10L, 1L);
        assertThrows(SecurityException.class, () ->
            service.registerTeam(referee, 1L, "FC Test", "TST", "Nha Trang", null, null, null, null));
        // Out of season scope
        assertThrows(SecurityException.class, () ->
            service.registerTeam(otherSeasonAdmin, 1L, "FC Test", "TST", "Nha Trang", null, null, null, null));
        // Identical home & away kit colors
        assertThrows(IllegalArgumentException.class, () ->
            service.registerTeam(coachA, 1L, "FC Kit", "KIT", "Cam Ranh", "#111111", "#111111", null, null));
    }

    @Test
    void mod0202_reviewTeamApproveRejectAndRequestRevision() throws Exception {
        Team team = service.registerTeam(coachA, 1L, "FC Cam Ranh", "CRU", "Cam Ranh", "#00F", "#FFF", "HLV C", null);

        // Coach cannot review
        assertThrows(SecurityException.class, () ->
            service.reviewTeam(coachA, team.getTeamId(), Team.STATUS_APPROVED, null));

        // Request revision (pending) without note -> rejected
        assertThrows(IllegalArgumentException.class, () ->
            service.reviewTeam(admin, team.getTeamId(), Team.STATUS_PENDING, "   "));

        // Request revision with note -> valid
        Team revised = service.reviewTeam(admin, team.getTeamId(), Team.STATUS_PENDING, "Thiếu danh sách BHL");
        assertEquals(Team.STATUS_PENDING, revised.getStatus());
        assertEquals("Thiếu danh sách BHL", revised.getReviewNote());

        // Approve -> valid
        Team approved = service.reviewTeam(admin, team.getTeamId(), Team.STATUS_APPROVED, "Hồ sơ đạt");
        assertEquals(Team.STATUS_APPROVED, approved.getStatus());

        // Public detail hides review_note
        Team publicView = service.getPublicApprovedTeam(team.getTeamId());
        assertNull(publicView.getReviewNote());
    }

    @Test
    void mod0203_updateClubProfileOwnershipAndJsonValidation() throws Exception {
        Team team = service.registerTeam(coachA, 1L, "FC Diên Khánh", "DK", "Diên Khánh", "#F00", "#FFF", "HLV D", null);

        // Coach A updates own club profile
        Team updated = service.updateClubProfile(coachA, team.getTeamId(), "DKFC", "Huyện Diên Khánh",
            "#DC2626", "#F8FAFC", "Lê Văn D", "{\"manager\":\"Phạm E\"}");
        assertEquals("DKFC", updated.getShortName());
        assertEquals("Lê Văn D", updated.getCoachName());

        // Coach B cannot edit Coach A's team
        assertThrows(SecurityException.class, () ->
            service.updateClubProfile(coachB, team.getTeamId(), "HACK", "X", "#000", "#FFF", "X", null));

        // Invalid management JSON
        assertThrows(IllegalArgumentException.class, () ->
            service.updateClubProfile(coachA, team.getTeamId(), "DKFC", "X", "#000", "#FFF", "X", "not-json"));
    }

    @Test
    void mod0204_closeSeasonRegistrationRequiresEligibleRosters() throws Exception {
        Team t1 = service.registerTeam(coachA, 1L, "FC Đội 1", "D1", "Nha Trang", "#111", "#FFF", "HLV 1", null);
        Team t2 = service.registerTeam(coachB, 1L, "FC Đội 2", "D2", "Ninh Hòa", "#222", "#FFF", "HLV 2", null);
        service.reviewTeam(admin, t1.getTeamId(), Team.STATUS_APPROVED, null);

        // Only 1 approved team -> cannot close
        assertThrows(IllegalStateException.class, () -> service.closeSeasonRegistration(admin, 1L));

        service.reviewTeam(admin, t2.getTeamId(), Team.STATUS_APPROVED, null);
        // 2 approved teams but 0 eligible players -> cannot close
        assertThrows(IllegalStateException.class, () -> service.closeSeasonRegistration(admin, 1L));

        // Seed 5 eligible players with jerseys for each team
        for (long teamId : List.of(t1.getTeamId(), t2.getTeamId())) {
            for (int i = 1; i <= 5; i++) {
                repos.playerRepo.insert(new Player(0L, teamId, "Cầu thủ " + i, LocalDate.of(2000, 1, i),
                    i == 1 ? Player.POS_GK : Player.POS_MF, i, true, null));
            }
        }

        // Coach cannot close season registration
        assertThrows(SecurityException.class, () -> service.closeSeasonRegistration(coachA, 1L));

        // Admin closes registration -> succeeds
        List<Team> official = service.closeSeasonRegistration(admin, 1L);
        assertEquals(2, official.size());
        assertTrue(repos.teamRepo.findSeasonInfo(1L).orElseThrow().isRegistrationClosed());

        // Coach cannot register new team or edit profile once registration is closed
        assertThrows(IllegalStateException.class, () ->
            service.registerTeam(coachA, 1L, "FC Muộn", "MUON", "Nha Trang", null, null, null, null));
        assertThrows(IllegalStateException.class, () ->
            service.updateClubProfile(coachA, t1.getTeamId(), "D1", "NT", "#111", "#FFF", "HLV", null));
    }
}
