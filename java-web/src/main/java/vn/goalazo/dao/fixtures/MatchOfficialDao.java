package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import vn.goalazo.model.fixtures.MatchOfficialItem;

public class MatchOfficialDao {

    public Map<Long, String> findCandidateOfficials(Connection conn) throws SQLException {
        String sql = "SELECT u.user_id, COALESCE(NULLIF(LTRIM(RTRIM(u.full_name)), N''), u.email) AS display_name, u.email "
                + "FROM dbo.[users] u "
                + "WHERE ISNULL(u.is_active, 1) = 1 "
                + "ORDER BY display_name ASC, u.user_id ASC";

        Map<Long, String> result = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("user_id");
                String name = rs.getString("display_name");
                String email = rs.getString("email");
                String label = (email != null && !email.isBlank() && !name.equalsIgnoreCase(email))
                        ? name + " (" + email + ")"
                        : name;
                result.put(id, label);
            }
        }
        return result;
    }

    public Long findUserIdByFullName(Connection conn, String fullName) throws SQLException {
        String sql = "SELECT TOP 1 user_id FROM dbo.[users] WHERE LOWER(LTRIM(RTRIM(full_name))) = LOWER(LTRIM(RTRIM(?)))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("user_id") : null;
            }
        }
    }

    public long insertQuickOfficialUser(Connection conn, long seasonId, String fullName) throws SQLException {
        String slug = slugify(fullName);
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        String username = (slug.isEmpty() ? "official" : slug) + "_" + suffix;
        if (username.length() > 60) {
            username = username.substring(0, 60);
        }
        String email = username + "@goalazo.local";

        long newUserId;
        String insertUserSql = "INSERT INTO dbo.[users] (username, email, password_hash, full_name, is_active) "
                + "VALUES (?, ?, N'quick_official_placeholder', ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, fullName);
            int affected = ps.executeUpdate();
            if (affected <= 0) {
                throw new SQLException("Không thể tạo tài khoản trọng tài/cán bộ mới");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Không lấy được user_id vừa tạo");
                }
                newUserId = keys.getLong(1);
            }
        }

        // Gắn thêm role 'referee' trong user_roles nếu tìm được competition_id của seasonId
        Long competitionId = findCompetitionIdBySeason(conn, seasonId);
        if (competitionId != null) {
            String insertRoleSql = "IF NOT EXISTS ("
                    + "SELECT 1 FROM dbo.[user_roles] WHERE user_id = ? AND scope_competition = ? AND scope_season = ? AND role = N'referee'"
                    + ") INSERT INTO dbo.[user_roles] (user_id, competition_id, season_id, role) VALUES (?, ?, ?, N'referee')";
            try (PreparedStatement ps = conn.prepareStatement(insertRoleSql)) {
                ps.setLong(1, newUserId);
                ps.setLong(2, competitionId);
                ps.setLong(3, seasonId);
                ps.setLong(4, newUserId);
                ps.setLong(5, competitionId);
                ps.setLong(6, seasonId);
                ps.executeUpdate();
            }
        }

        return newUserId;
    }

    private Long findCompetitionIdBySeason(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT competition_id FROM dbo.[seasons] WHERE season_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("competition_id") : null;
            }
        }
    }

    private String slugify(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return normalized.length() > 45 ? normalized.substring(0, 45) : normalized;
    }

    public boolean matchExistsInSeason(Connection conn, long seasonId, long matchId) throws SQLException {
        String sql = "SELECT COUNT(1) FROM dbo.[matches] WHERE season_id = ? AND match_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            ps.setLong(2, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public List<MatchOfficialItem> findBySeasonId(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT mo.official_id AS match_official_id, mo.match_id, mo.user_id, "
                + "COALESCE(NULLIF(LTRIM(RTRIM(u.full_name)), N''), u.email) AS official_name, "
                + "u.email AS official_email, mo.official_role, mo.assigned_by, mo.status "
                + "FROM dbo.[match_officials] mo "
                + "INNER JOIN dbo.[matches] m ON m.match_id = mo.match_id "
                + "LEFT JOIN dbo.[users] u ON u.user_id = mo.user_id "
                + "WHERE m.season_id = ? "
                + "ORDER BY mo.match_id ASC, mo.official_id ASC";

        List<MatchOfficialItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MatchOfficialItem item = new MatchOfficialItem();
                    item.setMatchOfficialId(rs.getLong("match_official_id"));
                    item.setMatchId(rs.getLong("match_id"));
                    item.setUserId(rs.getLong("user_id"));
                    item.setOfficialName(rs.getString("official_name"));
                    item.setOfficialEmail(rs.getString("official_email"));
                    item.setOfficialRole(rs.getString("official_role"));
                    long by = rs.getLong("assigned_by");
                    item.setAssignedBy(rs.wasNull() ? null : by);
                    item.setStatus(rs.getString("status"));
                    list.add(item);
                }
            }
        }
        return list;
    }

    public boolean existsDuplicateRole(Connection conn, long matchId, long userId, String officialRole) throws SQLException {
        String sql = "SELECT COUNT(1) FROM dbo.[match_officials] "
                + "WHERE match_id = ? AND user_id = ? AND official_role = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            ps.setLong(2, userId);
            ps.setString(3, officialRole);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void insertOfficial(Connection conn, long matchId, long userId, String officialRole, Long assignedBy, String status)
            throws SQLException {
        String sql = "INSERT INTO dbo.[match_officials] (match_id, user_id, official_role, assigned_by, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, matchId);
            ps.setLong(2, userId);
            ps.setString(3, officialRole);
            if (assignedBy != null) {
                ps.setLong(4, assignedBy);
            } else {
                ps.setNull(4, Types.BIGINT);
            }
            ps.setString(5, status);
            ps.executeUpdate();
        }
    }

    public boolean updateStatus(Connection conn, long matchOfficialId, String status) throws SQLException {
        String sql = "UPDATE dbo.[match_officials] SET status = ? WHERE official_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, matchOfficialId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteOfficial(Connection conn, long matchOfficialId) throws SQLException {
        String sql = "DELETE FROM dbo.[match_officials] WHERE official_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, matchOfficialId);
            return ps.executeUpdate() > 0;
        }
    }
}