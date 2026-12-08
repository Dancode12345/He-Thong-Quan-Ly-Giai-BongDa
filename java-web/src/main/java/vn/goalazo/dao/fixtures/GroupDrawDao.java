package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import vn.goalazo.model.fixtures.GroupDrawTeam;

public class GroupDrawDao {

    public List<GroupDrawTeam> findApprovedTeamsBySeason(Connection conn, long seasonId) throws SQLException {
        String sql = """
                SELECT t.team_id,
                       t.season_id,
                       t.group_id,
                       g.code AS group_code,
                       g.name AS group_name,
                       t.name,
                       t.short_name,
                       t.status
                FROM dbo.[teams] t
                LEFT JOIN dbo.[groups] g
                       ON g.group_id = t.group_id
                      AND g.season_id = t.season_id
                WHERE t.season_id = ?
                  AND LOWER(LTRIM(RTRIM(t.status))) = 'approved'
                ORDER BY t.team_id ASC
                """;
        List<GroupDrawTeam> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GroupDrawTeam item = new GroupDrawTeam();
                    item.setTeamId(rs.getLong("team_id"));
                    item.setSeasonId(rs.getLong("season_id"));
                    long gid = rs.getLong("group_id");
                    item.setGroupId(rs.wasNull() ? null : gid);
                    item.setGroupCode(rs.getString("group_code"));
                    item.setGroupName(rs.getString("group_name"));
                    item.setName(rs.getString("name"));
                    item.setShortName(rs.getString("short_name"));
                    item.setStatus(rs.getString("status"));
                    item.setSeedPot(1);
                    list.add(item);
                }
            }
        }
        return list;
    }

    public boolean updateTeamGroup(Connection conn, long seasonId, long teamId, Long groupId) throws SQLException {
        String sql = """
                UPDATE dbo.[teams]
                SET group_id = ?
                WHERE team_id = ?
                  AND season_id = ?
                  AND LOWER(LTRIM(RTRIM(status))) = 'approved'
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (groupId == null) {
                ps.setNull(1, Types.BIGINT);
            } else {
                ps.setLong(1, groupId);
            }
            ps.setLong(2, teamId);
            ps.setLong(3, seasonId);
            return ps.executeUpdate() > 0;
        }
    }
}