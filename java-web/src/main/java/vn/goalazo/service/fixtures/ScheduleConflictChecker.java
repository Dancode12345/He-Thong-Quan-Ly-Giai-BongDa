package vn.goalazo.service.fixtures;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import vn.goalazo.model.fixtures.ScheduleMatchItem;

public class ScheduleConflictChecker {

    public static final int DEFAULT_MATCH_GAP_MINUTES = 120;

    public void validateNoConflicts(
            ScheduleMatchItem targetMatch,
            Long candidateVenueId,
            LocalDateTime candidateTime,
            String candidateStatus,
            List<ScheduleMatchItem> allSeasonMatches,
            int minGapMinutes) {
        if (targetMatch == null) {
            throw new IllegalArgumentException("Không tìm thấy trận đấu cần cập nhật");
        }
        if (!"upcoming".equalsIgnoreCase(targetMatch.getStatus())) {
            throw new IllegalStateException("Chỉ thay đổi lịch trận chưa thi đấu");
        }
        if (!"upcoming".equalsIgnoreCase(candidateStatus) && !"cancelled".equalsIgnoreCase(candidateStatus)) {
            throw new IllegalArgumentException("Trạng thái kết quả do module kết quả quản lý");
        }
        if ("cancelled".equalsIgnoreCase(candidateStatus)) {
            return;
        }
        if (candidateTime == null || allSeasonMatches == null || allSeasonMatches.isEmpty()) {
            return;
        }

        int gap = minGapMinutes > 0 ? minGapMinutes : DEFAULT_MATCH_GAP_MINUTES;

        for (ScheduleMatchItem other : allSeasonMatches) {
            if (other == null || other.getMatchId() == targetMatch.getMatchId()) {
                continue;
            }
            if ("cancelled".equalsIgnoreCase(other.getStatus()) || other.getScheduledAt() == null) {
                continue;
            }

            long diffMinutes = Math.abs(Duration.between(candidateTime, other.getScheduledAt()).toMinutes());
            if (diffMinutes >= gap) {
                continue;
            }

            // 1. Trùng sân thi đấu
            if (candidateVenueId != null && other.getVenueId() != null
                    && candidateVenueId.equals(other.getVenueId())) {
                throw new IllegalStateException(
                        "Xung đột sân thi đấu với trận #" + other.getMatchId()
                                + " lúc " + other.getScheduledAtDisplay()
                                + " (cần cách nhau tối thiểu " + gap + " phút)");
            }

            // 2. Trùng đội bóng (1 đội đá 2 trận quá sát giờ)
            if (sharesTeam(targetMatch, other)) {
                throw new IllegalStateException(
                        "Xung đột lịch đội bóng với trận #" + other.getMatchId()
                                + " lúc " + other.getScheduledAtDisplay()
                                + " (cần cách nhau tối thiểu " + gap + " phút)");
            }
        }
    }

    private boolean sharesTeam(ScheduleMatchItem a, ScheduleMatchItem b) {
        Long aHome = a.getHomeTeamId();
        Long aAway = a.getAwayTeamId();
        Long bHome = b.getHomeTeamId();
        Long bAway = b.getAwayTeamId();

        if (aHome != null && (aHome.equals(bHome) || aHome.equals(bAway))) {
            return true;
        }
        return aAway != null && (aAway.equals(bHome) || aAway.equals(bAway));
    }
}
