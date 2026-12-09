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

    public Map<Long, String> listCandidateOfficials(long seasonId) throws SQLException {
        try (Connection conn = Database.open()) {
            return officialDao.findCandidateOfficials(conn, seasonId);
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
            conn.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conn.setAutoCommit(false);
            try {
            if (!officialDao.matchExistsInSeason(conn, seasonId, matchId)) {
                throw new IllegalArgumentException("Trận đấu #" + matchId + " không thuộc mùa giải #" + seasonId);
            }
            if (!officialDao.findCandidateOfficials(conn, seasonId).containsKey(userId)) throw new IllegalArgumentException("Tài khoản chưa có quyền trọng tài trong mùa giải này");
            if (officialDao.existsActiveConflict(conn, matchId, userId, normalizedRole)) {
                throw new IllegalStateException(
                        "Người dùng #" + userId + " đã được phân công vai trò " + normalizedRole + " cho trận #" + matchId);
            }
            officialDao.insertOfficial(conn, matchId, userId, normalizedRole, assignedBy, "assigned");
            conn.commit();
            } catch (SQLException | RuntimeException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    public void updateOfficialStatus(long seasonId, long matchOfficialId, String status) throws SQLException {
        if (matchOfficialId <= 0) {
            throw new IllegalArgumentException("matchOfficialId không hợp lệ");
        }
        String normalizedStatus = (status == null) ? "" : status.trim().toLowerCase();
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Trạng thái phân công không hợp lệ: " + status);
        }
        try (Connection conn = Database.open()) {
            boolean updated = officialDao.updateStatus(conn, seasonId, matchOfficialId, normalizedStatus);
            if (!updated) {
                throw new IllegalArgumentException("Không tìm thấy bản ghi phân công #" + matchOfficialId);
            }
        }
    }

    public void removeOfficial(long seasonId, long matchOfficialId) throws SQLException {
        if (matchOfficialId <= 0) {
            throw new IllegalArgumentException("matchOfficialId không hợp lệ");
        }
        try (Connection conn = Database.open()) {
            boolean deleted = officialDao.updateStatus(conn, seasonId, matchOfficialId, "cancelled");
            if (!deleted) {
                throw new IllegalArgumentException("Không tìm thấy bản ghi phân công #" + matchOfficialId);
            }
        }
    }
}
