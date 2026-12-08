package vn.goalazo.service.fixtures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.KnockoutMatchDraft;

class KnockoutBracketGeneratorTest {

    private final KnockoutBracketGenerator generator = new KnockoutBracketGenerator();

    private List<GroupDrawTeam> makeTeams(long seasonId, int count, String status) {
        List<GroupDrawTeam> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            GroupDrawTeam t = new GroupDrawTeam();
            t.setTeamId(i);
            t.setSeasonId(seasonId);
            t.setName("Team " + i);
            t.setShortName("T" + i);
            t.setStatus(status);
            list.add(t);
        }
        return list;
    }

    @Test
    void eightTeams_createsQuarterSemisAndFinalWithProperNextSlots() {
        List<KnockoutMatchDraft> matches = generator.generate(1L, makeTeams(1L, 8, "approved"));

        assertEquals(7, matches.size());

        assertEquals("quarterfinal", matches.get(0).getStage());
        assertEquals(1L, matches.get(0).getHomeTeamId());
        assertEquals(8L, matches.get(0).getAwayTeamId());
        assertEquals(4, matches.get(0).getNextTempIndex());
        assertEquals("home", matches.get(0).getNextSlot());

        assertEquals(2L, matches.get(1).getHomeTeamId());
        assertEquals(7L, matches.get(1).getAwayTeamId());
        assertEquals(4, matches.get(1).getNextTempIndex());
        assertEquals("away", matches.get(1).getNextSlot());

        assertEquals("semifinal", matches.get(4).getStage());
        assertNull(matches.get(4).getHomeTeamId());
        assertNull(matches.get(4).getAwayTeamId());
        assertEquals(6, matches.get(4).getNextTempIndex());
        assertEquals("home", matches.get(4).getNextSlot());

        assertEquals("semifinal", matches.get(5).getStage());
        assertEquals(6, matches.get(5).getNextTempIndex());
        assertEquals("away", matches.get(5).getNextSlot());

        assertEquals("final", matches.get(6).getStage());
        assertNull(matches.get(6).getNextTempIndex());
        assertNull(matches.get(6).getNextSlot());
    }

    @Test
    void fourTeams_createsSemifinalAndFinal() {
        List<KnockoutMatchDraft> matches = generator.generate(1L, makeTeams(1L, 4, "approved"));

        assertEquals(3, matches.size());
        assertEquals("semifinal", matches.get(0).getStage());
        assertEquals(1L, matches.get(0).getHomeTeamId());
        assertEquals(4L, matches.get(0).getAwayTeamId());
        assertEquals(2, matches.get(0).getNextTempIndex());
        assertEquals("home", matches.get(0).getNextSlot());

        assertEquals("semifinal", matches.get(1).getStage());
        assertEquals(2L, matches.get(1).getHomeTeamId());
        assertEquals(3L, matches.get(1).getAwayTeamId());
        assertEquals(2, matches.get(1).getNextTempIndex());
        assertEquals("away", matches.get(1).getNextSlot());

        assertEquals("final", matches.get(2).getStage());
        assertNull(matches.get(2).getNextTempIndex());
    }

    @Test
    void twoTeams_createsSingleFinalMatch() {
        List<KnockoutMatchDraft> matches = generator.generate(1L, makeTeams(1L, 2, "approved"));

        assertEquals(1, matches.size());
        assertEquals("final", matches.get(0).getStage());
        assertNotNull(matches.get(0).getHomeTeamId());
        assertNotNull(matches.get(0).getAwayTeamId());
        assertNull(matches.get(0).getNextTempIndex());
        assertNull(matches.get(0).getNextSlot());
    }

    @Test
    void rejectsInvalidTeamCountsOrUnapprovedTeams() {
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(1L, makeTeams(1L, 3, "approved")));
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(1L, makeTeams(1L, 6, "approved")));
        assertThrows(IllegalArgumentException.class,
                () -> generator.generate(1L, makeTeams(1L, 4, "pending")));
    }
}