package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.goalazo.model.fixtures.MatchOfficialItem;

public class MatchOfficialDao {

    public Map<Long, String> findCandidateOfficials(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT u.user_id, COALESCE(NULLIF(LTRIM(RTRIM(u.full_name)), N''), u.email) AS display_name, u.email "
                + "FROM dbo.[users] u "
                + "WHERE u.is_active = 1 AND EXISTS (SELECT 1 FROM dbo.user_roles r JOIN dbo.seasons s ON s.competition_id=r.competition_id WHERE r.user_id=u.user_id AND r.role=N'referee' AND s.season_id=? AND (r.season_id IS NULL OR r.season_id=s.season_id)) "
                + "ORDER BY display_name ASC, u.user_id ASC";

        Map<Long, String> result = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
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
        }
        return result;
    }

    public boolean matchExistsInSeason(Connection conn, long seasonId, long matchId) throws SQLException {
        String sql = "SELECT COUNT(1) FROM dbo.[matches] WHERE season_id = ? AND match_id = ? AND status = N'upcoming'";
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

    public boolean existsActiveConflict(Connection conn, long matchId, long userId, String officialRole) throws SQLException {
        String sql = """
            SELECT COUNT(1) FROM dbo.match_officials o JOIN dbo.matches m ON m.match_id=o.match_id
            JOIN dbo.matches target ON target.match_id=?
            WHERE o.status<>'cancelled' AND
            ((o.match_id=target.match_id AND (o.user_id=? OR (?=N'referee' AND o.official_role=N'referee')))
             OR (o.user_id=? AND o.match_id<>target.match_id AND m.status IN ('upcoming','live')
                AND m.scheduled_at IS NOT NULL AND target.scheduled_at IS NOT NULL
                AND ABS(DATEDIFF_BIG(SECOND,m.scheduled_at,target.scheduled_at))<7200))
            """;
        try (PreparedStatement ps=conn.prepareStatement(sql)) {
            ps.setLong(1,matchId);ps.setLong(2,userId);ps.setString(3,officialRole);ps.setLong(4,userId);
            try(ResultSet rs=ps.executeQuery()){return rs.next()&&rs.getInt(1)>0;}
        }
    }

    public void insertOfficial(Connection conn, long matchId, long userId, String officialRole, Long assignedBy, String status)
            throws SQLException {
        try (PreparedStatement old=conn.prepareStatement("UPDATE dbo.match_officials SET assigned_by=?,status=N'assigned' WHERE match_id=? AND user_id=? AND official_role=? AND status=N'cancelled'")) {
            if(assignedBy==null)old.setNull(1,Types.BIGINT);else old.setLong(1,assignedBy);
            old.setLong(2,matchId);old.setLong(3,userId);old.setString(4,officialRole);
            if(old.executeUpdate()>0)return;
        }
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

    public boolean updateStatus(Connection conn, long seasonId, long matchOfficialId, String status) throws SQLException {
        String sql = "UPDATE o SET status=? FROM dbo.match_officials o JOIN dbo.matches m ON m.match_id=o.match_id "
                + "WHERE o.official_id=? AND m.season_id=? AND m.status=N'upcoming' AND (o.status<>N'cancelled' OR ?=N'cancelled')";
        try(PreparedStatement ps=conn.prepareStatement(sql)){
            ps.setString(1,status);ps.setLong(2,matchOfficialId);ps.setLong(3,seasonId);ps.setString(4,status);
            return ps.executeUpdate()>0;
        }
    }
}
