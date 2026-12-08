package vn.goalazo.service.fixtures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.RoundRobinMatchDraft;

class RoundRobinSchedulerTest {

    private final RoundRobinScheduler scheduler = new RoundRobinScheduler();

    private List<GroupDrawTeam> makeTeams(long seasonId, Long groupId, int count, String status) {
        List<GroupDrawTeam> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            GroupDrawTeam t = new GroupDrawTeam();
            t.setTeamId(i);
            t.setSeasonId(seasonId);
            t.setGroupId(groupId);
            t.setName("Team " + i);
            t.setShortName("T" + i);
            t.setStatus(status);
            list.add(t);
        }
        return list;
    }

    @Test
    void evenTeamsSingleRoundRobin_generatesExactMatchesAndPairsOnce() {
        List<GroupDrawTeam> teams = makeTeams(1L, 10L, 4, "approved");
        List<RoundRobinMatchDraft> matches = scheduler.generate(1L, 10L, teams, false);

        // 4 đội -> 3 vòng, mỗi vòng 2 trận -> tổng 6 trận
        assertEquals(6, matches.size());
        assertEquals("group", matches.get(0).getStage());

        Map<String, Integer> pairCounts = new HashMap<>();
        for (RoundRobinMatchDraft m : matches) {
            assertNotEquals(m.getHomeTeamId(), m.getAwayTeamId());
            assertTrue(m.getRoundNumber() >= 1 && m.getRoundNumber() <= 3);
            long minId = Math.min(m.getHomeTeamId(), m.getAwayTeamId());
            long maxId = Math.max(m.getHomeTeamId(), m.getAwayTeamId());
            String key = minId + "-" + maxId;
            pairCounts.put(key, pairCounts.getOrDefault(key, 0) + 1);
        }

        assertEquals(6, pairCounts.size());
        for (int cnt : pairCounts.values()) {
            assertEquals(1, cnt);
        }
    }

    @Test
    void oddTeamsDoubleRoundRobin_skipsByeAndSwapsHomeAwayInSecondLeg() {
        List<GroupDrawTeam> teams = makeTeams(1L, null, 5, "approved");
        List<RoundRobinMatchDraft> matches = scheduler.generate(1L, null, teams, true);

        // 5 đội -> thêm BYE thành 6 (5 vòng lượt đi * 2 trận = 10 trận), đá 2 lượt -> 20 trận
        assertEquals(20, matches.size());
        assertEquals("roundrobin", matches.get(0).getStage());

        Map<String, Integer> directedCounts = new HashMap<>();
        for (RoundRobinMatchDraft m : matches) {
            assertTrue(m.getRoundNumber() >= 1 && m.getRoundNumber() <= 10);
            String directedKey = m.getHomeTeamId() + "->" + m.getAwayTeamId();
            directedCounts.put(directedKey, directedCounts.getOrDefault(directedKey, 0) + 1);
        }

        // 5 đội có 5*4 = 20 cặp có hướng, mỗi cặp có đúng 1 lượt đi hoặc 1 lượt về
        assertEquals(20, directedCounts.size());
        for (int cnt : directedCounts.values()) {
            assertEquals(1, cnt);
        }
    }

    @Test
    void rejectsUnapprovedOrWrongSeasonOrTooFewTeams() {
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.generate(1L, 10L, makeTeams(1L, 10L, 1, "approved"), false));

        List<GroupDrawTeam> pendingTeams = makeTeams(1L, 10L, 3, "pending");
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.generate(1L, 10L, pendingTeams, false));

        List<GroupDrawTeam> wrongSeason = makeTeams(2L, 10L, 3, "approved");
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.generate(1L, 10L, wrongSeason, false));
    }
}