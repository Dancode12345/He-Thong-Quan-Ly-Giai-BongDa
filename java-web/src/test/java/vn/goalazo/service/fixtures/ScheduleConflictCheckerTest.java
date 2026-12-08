package vn.goalazo.service.fixtures;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.goalazo.model.fixtures.ScheduleMatchItem;

class ScheduleConflictCheckerTest {

    private final ScheduleConflictChecker checker = new ScheduleConflictChecker();

    private ScheduleMatchItem match(long id, Long venueId, Long homeId, Long awayId, LocalDateTime time, String status) {
        ScheduleMatchItem m = new ScheduleMatchItem();
        m.setMatchId(id);
        m.setSeasonId(1L);
        m.setVenueId(venueId);
        m.setHomeTeamId(homeId);
        m.setAwayTeamId(awayId);
        m.setScheduledAt(time);
        m.setStatus(status);
        return m;
    }

    @Test
    void detectsSameVenueConflictWithinGap() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 15, 15, 0);
        ScheduleMatchItem m1 = match(1L, 100L, 1L, 2L, base, "upcoming");
        ScheduleMatchItem m2 = match(2L, null, 3L, 4L, null, "upcoming");

        // Trùng sân 100L lúc 16:00 (cách 60 phút < 120 phút) -> báo lỗi
        assertThrows(IllegalStateException.class,
                () -> checker.validateNoConflicts(m2, 100L, base.plusMinutes(60), "upcoming", List.of(m1, m2), 120));

        // Cách đúng 120 phút -> hợp lệ
        assertDoesNotThrow(
                () -> checker.validateNoConflicts(m2, 100L, base.plusMinutes(120), "upcoming", List.of(m1, m2), 120));
    }

    @Test
    void detectsSameTeamConflictAcrossDifferentVenues() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 15, 15, 0);
        ScheduleMatchItem m1 = match(1L, 100L, 1L, 2L, base, "upcoming");
        ScheduleMatchItem m2 = match(2L, null, 2L, 5L, null, "upcoming");

        // Đội #2 đá lúc 15:00 ở sân 100, xếp đá tiếp lúc 16:30 ở sân 200 -> báo lỗi trùng đội
        assertThrows(IllegalStateException.class,
                () -> checker.validateNoConflicts(m2, 200L, base.plusMinutes(90), "upcoming", List.of(m1, m2), 120));
    }

    @Test
    void rejectsChangingResultOrEditingLiveMatch() {
        LocalDateTime time=LocalDateTime.of(2026,12,15,15,0);
        ScheduleMatchItem upcoming=match(1L,100L,1L,2L,time,"upcoming");
        ScheduleMatchItem live=match(2L,200L,3L,4L,time,"live");
        assertThrows(IllegalArgumentException.class,()->checker.validateNoConflicts(upcoming,100L,time,"finished",List.of(upcoming),120));
        assertThrows(IllegalStateException.class,()->checker.validateNoConflicts(live,200L,time,"upcoming",List.of(live),120));
    }
    
    @Test
    void allowsCancelledMatchAndBlocksFinishedMatchEdit() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 15, 15, 0);
        ScheduleMatchItem cancelled = match(1L, 100L, 1L, 2L, base, "cancelled");
        ScheduleMatchItem m2 = match(2L, null, 1L, 3L, null, "upcoming");

        // Trận #1 đã bị hủy nên không gây xung đột
        assertDoesNotThrow(
                () -> checker.validateNoConflicts(m2, 100L, base, "upcoming", List.of(cancelled, m2), 120));

        ScheduleMatchItem finished = match(3L, 100L, 4L, 5L, base, "finished");
        assertThrows(IllegalStateException.class,
                () -> checker.validateNoConflicts(finished, 100L, base.plusDays(1), "upcoming", List.of(finished), 120));
    }
}
