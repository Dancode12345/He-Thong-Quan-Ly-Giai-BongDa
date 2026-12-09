package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.ScheduleMatchDao;
import vn.goalazo.model.fixtures.ScheduleMatchItem;

public class ScheduleMatchService {

    private static final Set<String> ALLOWED_STATUSES = Set.of("upcoming", "cancelled");

    private final ScheduleMatchDao scheduleDao = new ScheduleMatchDao();
    private final ScheduleConflictChecker conflictChecker = new ScheduleConflictChecker();

    public Map<Long, String> listActiveVenues() throws SQLException {
        try (Connection conn = Database.open()) {
            return scheduleDao.findActiveVenues(conn);
        }
    }

    public long createOrGetVenueByName(String rawVenueName) throws SQLException {
        if (rawVenueName == null || rawVenueName.isBlank()) {
            throw new IllegalArgumentException("Tên sân thi đấu không được để trống");
        }
        String normalized = rawVenueName.trim().replaceAll("\\s+", " ");
        if (normalized.length() > 150) {
            throw new IllegalArgumentException("Tên sân thi đấu tối đa 150 ký tự");
        }

        try (Connection conn = Database.open()) {
            Long existingId = scheduleDao.findVenueIdByName(conn, normalized);
            if (existingId != null) {
                if (!scheduleDao.findActiveVenues(conn).containsKey(existingId)) throw new IllegalStateException("Sân đã tồn tại nhưng đang ngừng hoạt động");
                return existingId;
            }
            return scheduleDao.insertVenue(conn, normalized);
        }
    }

    public List<ScheduleMatchItem> listMatchesBySeason(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return scheduleDao.findMatchesBySeason(conn, seasonId);
        }
    }

    public void updateSchedule(
            long seasonId,
            long matchId,
            Long venueId,
            LocalDateTime scheduledAt,
            String status) throws SQLException {
        if (seasonId <= 0 || matchId <= 0) {
            throw new IllegalArgumentException("seasonId hoặc matchId không hợp lệ");
        }
        String normalizedStatus = (status == null || status.isBlank()) ? "upcoming" : status.trim().toLowerCase();
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Trạng thái trận đấu không hợp lệ: " + status);
        }

        try (Connection conn = Database.open()) {
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
            Map<Long, String> activeVenues = scheduleDao.findActiveVenues(conn);
            if (venueId != null && !activeVenues.containsKey(venueId)) {
                throw new IllegalArgumentException("Sân thi đấu ID " + venueId + " không tồn tại hoặc đang ngừng hoạt động");
            }

            List<ScheduleMatchItem> allMatches = scheduleDao.findMatchesForConflict(conn, seasonId, venueId);
            ScheduleMatchItem target = null;
            for (ScheduleMatchItem m : allMatches) {
                if (m.getMatchId() == matchId && m.getSeasonId() == seasonId) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                throw new IllegalArgumentException("Không tìm thấy trận đấu #" + matchId + " trong mùa giải #" + seasonId);
            }

            conflictChecker.validateNoConflicts(
                    target,
                    venueId,
                    scheduledAt,
                    normalizedStatus,
                    allMatches,
                    ScheduleConflictChecker.DEFAULT_MATCH_GAP_MINUTES);

            boolean updated = scheduleDao.updateMatchSchedule(conn, seasonId, matchId, venueId, scheduledAt, normalizedStatus);
            if (!updated) {
                throw new SQLException("Không thể cập nhật lịch cho trận #" + matchId);
            }
            conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }
}
