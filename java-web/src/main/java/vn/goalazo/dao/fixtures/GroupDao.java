package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import vn.goalazo.model.fixtures.GroupItem;

public class GroupDao {

    public List<GroupItem> findBySeasonId(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT group_id, season_id, code, name, sort_order, is_locked "
                   + "FROM dbo.[groups] "
                   + "WHERE season_id = ? "
                   + "ORDER BY sort_order ASC, group_id ASC";
        List<GroupItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public GroupItem findByIdAndSeason(Connection conn, long groupId, long seasonId) throws SQLException {
        String sql = "SELECT group_id, season_id, code, name, sort_order, is_locked "
                   + "FROM dbo.[groups] "
                   + "WHERE group_id = ? AND season_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, groupId);
            ps.setLong(2, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public long insert(Connection conn, GroupItem group) throws SQLException {
        String sql = "INSERT INTO dbo.[groups] (season_id, code, name, sort_order, is_locked) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, group.getSeasonId());
            ps.setString(2, group.getCode());
            if (group.getName() == null || group.getName().isBlank()) {
                ps.setNull(3, Types.NVARCHAR);
            } else {
                ps.setString(3, group.getName());
            }
            ps.setInt(4, group.getSortOrder());
            ps.setBoolean(5, group.isLocked());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    group.setGroupId(id);
                    return id;
                }
            }
        }
        return 0L;
    }

    public boolean updateInfo(Connection conn, GroupItem group) throws SQLException {
        String sql = "UPDATE dbo.[groups] "
                   + "SET code = ?, name = ?, sort_order = ?, is_locked = ? "
                   + "WHERE group_id = ? AND season_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, group.getCode());
            if (group.getName() == null || group.getName().isBlank()) {
                ps.setNull(2, Types.NVARCHAR);
            } else {
                ps.setString(2, group.getName());
            }
            ps.setInt(3, group.getSortOrder());
            ps.setBoolean(4, group.isLocked());
            ps.setLong(5, group.getGroupId());
            ps.setLong(6, group.getSeasonId());
            return ps.executeUpdate() > 0;
        }
    }

    private GroupItem mapRow(ResultSet rs) throws SQLException {
        GroupItem item = new GroupItem();
        item.setGroupId(rs.getLong("group_id"));
        item.setSeasonId(rs.getLong("season_id"));
        item.setCode(rs.getString("code"));
        item.setName(rs.getString("name"));
        item.setSortOrder(rs.getInt("sort_order"));
        item.setLocked(rs.getBoolean("is_locked"));
        return item;
    }
}