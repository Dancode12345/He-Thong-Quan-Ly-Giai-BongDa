package vn.goalazo.service.fixtures;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.goalazo.config.Database;
import vn.goalazo.dao.fixtures.MatchOfficialDao;
import vn.goalazo.model.fixtures.MatchOfficialItem;

public class MatchOfficialService {

    private static final Set<String> ALLOWED_ROLES = Set.of("referee", "assistant", "supervisor");
    private static final Set<String> ALLOWED_STATUSES = Set.of("assigned", "confirmed", "cancelled");

    private final MatchOfficialDao officialDao = new MatchOfficialDao();

    public Map<Long, String> listCandidateOfficials() throws SQLException {
        try (Connection conn = Database.open()) {
            return officialDao.findCandidateOfficials(conn);
        }
    }

    public long createOrGetOfficialUserByName(long seasonId, String rawFullName) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        if (rawFullName == null || rawFullName.isBlank()) {
            throw new IllegalArgumentException("Tên trọng tài / cán bộ không được để trống");
        }
        String normalized = rawFullName.trim().replaceAll("\\s+", " ");
        if (normalized.length() > 150) {
            throw new IllegalArgumentException("Tên trọng tài / cán bộ tối đa 150 ký tự");
        }

        try (Connection conn = Database.open()) {
            Long existingId = officialDao.findUserIdByFullName(conn, normalized);
            if (existingId != null) {
                return existingId;
            }
            boolean prevAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                long newId = officialDao.insertQuickOfficialUser(conn, seasonId, normalized);
                conn.commit();
                return newId;
            } catch (Exception ex) {
                conn.rollback();
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException rtEx) {
                    throw rtEx;
                }
                throw new SQLException("Lỗi khi tạo trọng tài/cán bộ mới", ex);
            } finally {
                conn.setAutoCommit(prevAuto);
            }
        }
    }

    public List<MatchOfficialItem> listOfficialsBySeason(long seasonId) throws SQLException {
        if (seasonId <= 0) {
            throw new IllegalArgumentException("seasonId phải lớn hơn 0");
        }
        try (Connection conn = Database.open()) {
            return officialDao.findBySeasonId(conn, seasonId);
        }
    }

    public void assignOfficial(long seasonId, long matchId, long userId, String role, Long assignedBy)
            throws SQLException {
        if (seasonId <= 0 || matchId <= 0 || userId <= 0) {
            throw new IllegalArgumentException("seasonId, matchId hoặc userId không hợp lệ");
        }
        String normalizedRole = (role == null) ? "" : role.trim().toLowerCase();
        if (!ALLOWED_ROLES.contains(normalizedRole)) {
            throw new IllegalArgumentException("Vai trò trọng tài/cán bộ không hợp lệ: " + role);
        }

        try (Connection conn = Database.open()) {
            if (!officialDao.matchExistsInSeason(conn, seasonId, matchId)) {
                throw new IllegalArgumentException("Trận đấu #" + matchId + " không thuộc mùa giải #" + seasonId);
            }
            if (officialDao.existsDuplicateRole(conn, matchId, userId, normalizedRole)) {
                throw new IllegalStateException(
                        "Người dùng #" + userId + " đã được phân công vai trò " + normalizedRole + " cho trận #" + matchId);
            }
            officialDao.insertOfficial(conn, matchId, userId, normalizedRole, assignedBy, "assigned");
        }
    }

    public void updateOfficialStatus(long matchOfficialId, String status) throws SQLException {
        if (matchOfficialId <= 0) {
            throw new IllegalArgumentException("matchOfficialId không hợp lệ");
        }
        String normalizedStatus = (status == null) ? "" : status.trim().toLowerCase();
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Trạng thái phân công không hợp lệ: " + status);
        }
        try (Connection conn = Database.open()) {
            boolean updated = officialDao.updateStatus(conn, matchOfficialId, normalizedStatus);
            if (!updated) {
                throw new IllegalArgumentException("Không tìm thấy bản ghi phân công #" + matchOfficialId);
            }
        }
    }

    public void removeOfficial(long matchOfficialId) throws SQLException {
        if (matchOfficialId <= 0) {
            throw new IllegalArgumentException("matchOfficialId không hợp lệ");
        }
        try (Connection conn = Database.open()) {
            boolean deleted = officialDao.deleteOfficial(conn, matchOfficialId);
            if (!deleted) {
                throw new IllegalArgumentException("Không tìm thấy bản ghi phân công #" + matchOfficialId);
            }
        }
    }
}