package vn.goalazo.service.teams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.teams.*;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

final class PlayerAndDocumentServiceTest {
    private InMemoryTeamsRepos repos;
    private PlayerService playerService;
    private PlayerDocumentService docService;
    private TeamsActor admin;
    private TeamsActor coachA;
    private TeamsActor coachB;
    private long teamAId;
    private long teamBId;

    @BeforeEach
    void setUp() throws Exception {
        repos = new InMemoryTeamsRepos();
        repos.addSeason(new SeasonRegistrationInfo(1L, 10L, "Mùa 2026", 11, "draft", false));
        TeamService teamService = new TeamService(repos.teamRepo, repos.playerRepo);
        playerService = new PlayerService(repos.teamRepo, repos.playerRepo);
        docService = new PlayerDocumentService(repos.teamRepo, repos.playerRepo, repos.docRepo);

        admin = new TeamsActor(100L, TeamsActor.ROLE_ADMIN, 10L, 1L);
        coachA = new TeamsActor(201L, TeamsActor.ROLE_COACH, 10L, 1L);
        coachB = new TeamsActor(202L, TeamsActor.ROLE_COACH, 10L, 1L);

        teamAId = teamService.registerTeam(coachA, 1L, "FC Nha Trang", "NT", "Nha Trang", "#111", "#FFF", "HLV A", null).getTeamId();
        teamBId = teamService.registerTeam(coachB, 1L, "FC Vạn Ninh", "VN", "Vạn Ninh", "#222", "#FFF", "HLV B", null).getTeamId();
    }

    @Test
    void mod0301_registerUpdateDeletePlayerAndScopeChecks() throws Exception {
        Player p = playerService.registerPlayer(coachA, teamAId, "Nguyễn Văn Hùng",
            LocalDate.of(2002, 5, 10), "fw", 9);
        assertTrue(p.getPlayerId() > 0);
        assertEquals("FW", p.getPosition());
        assertFalse(p.isEligible());

        // Invalid position
        assertThrows(IllegalArgumentException.class, () ->
            playerService.registerPlayer(coachA, teamAId, "Trần Văn Sai", LocalDate.of(2001, 1, 1), "ST", 10));

        // Future birth date
        assertThrows(IllegalArgumentException.class, () ->
            playerService.registerPlayer(coachA, teamAId, "Trần Tương Lai", LocalDate.now().plusDays(1), "MF", 11));

        // Coach B cannot register player for Coach A's team
        assertThrows(SecurityException.class, () ->
            playerService.registerPlayer(coachB, teamAId, "Xâm nhập", LocalDate.of(2000, 1, 1), "DF", 12));

        // Update & delete
        Player updated = playerService.updatePlayer(coachA, p.getPlayerId(), "Nguyễn Văn Hùng (C)",
            LocalDate.of(2002, 5, 10), "MF", 10);
        assertEquals("MF", updated.getPosition());
        assertEquals(10, updated.getJerseyNumber());

        playerService.deletePlayer(coachA, p.getPlayerId());
        assertTrue(repos.playerRepo.findById(p.getPlayerId()).isEmpty());
    }

    @Test
    void mod0303_jerseyNumberBoundsUniquenessAndAtomicSwap() throws Exception {
        Player p1 = playerService.registerPlayer(coachA, teamAId, "Cầu thủ 1", LocalDate.of(2001, 3, 1), "GK", 1);
        Player p2 = playerService.registerPlayer(coachA, teamAId, "Cầu thủ 2", LocalDate.of(2001, 4, 1), "FW", 10);

        // Out of range 1..99
        assertThrows(IllegalArgumentException.class, () -> playerService.assignJerseyNumber(coachA, p1.getPlayerId(), 0));
        assertThrows(IllegalArgumentException.class, () -> playerService.assignJerseyNumber(coachA, p1.getPlayerId(), 100));
        assertThrows(IllegalArgumentException.class, () -> playerService.assignJerseyNumber(coachA, p1.getPlayerId(), -5));

        // Duplicate jersey in same team -> rejected
        assertThrows(IllegalArgumentException.class, () -> playerService.assignJerseyNumber(coachA, p2.getPlayerId(), 1));

        // Same jersey in DIFFERENT team -> allowed
        Player otherTeamPlayer = playerService.registerPlayer(coachB, teamBId, "Cầu thủ đội B", LocalDate.of(2000, 2, 2), "GK", 1);
        assertEquals(1, otherTeamPlayer.getJerseyNumber());

        // Atomic swap within same team
        playerService.swapJerseyNumbers(coachA, teamAId, p1.getPlayerId(), p2.getPlayerId());
        assertEquals(10, repos.playerRepo.findById(p1.getPlayerId()).orElseThrow().getJerseyNumber());
        assertEquals(1, repos.playerRepo.findById(p2.getPlayerId()).orElseThrow().getJerseyNumber());

        // Cross-team swap -> rejected
        assertThrows(IllegalArgumentException.class, () ->
            playerService.swapJerseyNumbers(admin, teamAId, p1.getPlayerId(), otherTeamPlayer.getPlayerId()));
    }

    @Test
    void mod0302_documentVerificationPrivateKeyAndEligibilityToggle() throws Exception {
        Player p = playerService.registerPlayer(coachA, teamAId, "Lê Minh Quân", LocalDate.of(2001, 8, 15), "DF", 4);

        // Reject public paths, URLs, or path traversal
        assertThrows(IllegalArgumentException.class, () ->
            docService.submitDocument(coachA, p.getPlayerId(), "identity", "public/cccd.jpg"));
        assertThrows(IllegalArgumentException.class, () ->
            docService.submitDocument(coachA, p.getPlayerId(), "identity", "../secret/cccd.jpg"));
        assertThrows(IllegalArgumentException.class, () ->
            docService.submitDocument(coachA, p.getPlayerId(), "identity", "https://cdn.example.com/cccd.jpg"));

        // Submit 3 required documents with safe private storage keys
        PlayerDocument d1 = docService.submitDocument(coachA, p.getPlayerId(), "identity", "private/s1/t1/p1-id.enc");
        PlayerDocument d2 = docService.submitDocument(coachA, p.getPlayerId(), "medical", "private/s1/t1/p1-med.enc");
        PlayerDocument d3 = docService.submitDocument(coachA, p.getPlayerId(), "insurance", "private/s1/t1/p1-ins.enc");

        // Coach cannot verify documents
        assertThrows(SecurityException.class, () ->
            docService.verifyDocument(coachA, d1.getDocumentId(), PlayerDocument.STATUS_APPROVED));

        // Approve 2 of 3 -> still not eligible
        docService.verifyDocument(admin, d1.getDocumentId(), PlayerDocument.STATUS_APPROVED);
        docService.verifyDocument(admin, d2.getDocumentId(), PlayerDocument.STATUS_APPROVED);
        assertFalse(repos.playerRepo.findById(p.getPlayerId()).orElseThrow().isEligible());

        // Approve 3rd -> becomes eligible = true
        docService.verifyDocument(admin, d3.getDocumentId(), PlayerDocument.STATUS_APPROVED);
        assertTrue(repos.playerRepo.findById(p.getPlayerId()).orElseThrow().isEligible());

        // A pending replacement immediately invalidates eligibility.
        PlayerDocument replacement=docService.submitDocument(coachA,p.getPlayerId(),"identity","private/s1/t1/replacement.enc");
        assertFalse(repos.playerRepo.findById(p.getPlayerId()).orElseThrow().isEligible());
        docService.verifyDocument(admin,replacement.getDocumentId(),PlayerDocument.STATUS_APPROVED);
        assertTrue(repos.playerRepo.findById(p.getPlayerId()).orElseThrow().isEligible());

        // Reject medical -> flips back to eligible = false
        docService.verifyDocument(admin, d2.getDocumentId(), PlayerDocument.STATUS_REJECTED);
        assertFalse(repos.playerRepo.findById(p.getPlayerId()).orElseThrow().isEligible());
    }
}
