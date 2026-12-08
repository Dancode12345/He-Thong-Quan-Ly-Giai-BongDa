package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.RoundRobinMatchDraft;

public class RoundRobinMatchDao {

    public List<GroupDrawTeam> findApprovedTeams(Connection conn, long seasonId, Long groupId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT t.team_id, t.season_id, t.group_id, t.name, t.short_name, t.status, "
                + "g.code AS group_code, g.name AS group_name "
                + "FROM dbo.[teams] t "
                + "LEFT JOIN dbo.[groups] g ON g.group_id = t.group_id AND g.season_id = t.season_id "
                + "WHERE t.season_id = ? AND t.status = N'approved' ");

        if (groupId != null) {
            sql.append("AND t.group_id = ? ");
        }
        sql.append("ORDER BY t.team_id ASC");

        List<GroupDrawTeam> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setLong(1, seasonId);
            if (groupId != null) {
                ps.setLong(2, groupId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GroupDrawTeam item = new GroupDrawTeam();
                    item.setTeamId(rs.getLong("team_id"));
                    item.setSeasonId(rs.getLong("season_id"));
                    long gid = rs.getLong("group_id");
                    item.setGroupId(rs.wasNull() ? null : gid);
                    item.setName(rs.getString("name"));
                    item.setShortName(rs.getString("short_name"));
                    item.setStatus(rs.getString("status"));
                    item.setGroupCode(rs.getString("group_code"));
                    item.setGroupName(rs.getString("group_name"));
                    list.add(item);
                }
            }
        }
        return list;
    }

    public int countExistingMatches(Connection conn, long seasonId, Long groupId, String stage) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(1) FROM dbo.[matches] WHERE season_id = ? AND stage = ? ");
        if (groupId != null) {
            sql.append("AND group_id = ? ");
        } else {
            sql.append("AND group_id IS NULL ");
        }

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setLong(1, seasonId);
            ps.setString(2, stage);
            if (groupId != null) {
                ps.setLong(3, groupId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int insertMatchesBatch(Connection conn, List<RoundRobinMatchDraft> drafts) throws SQLException {
        String sql = "INSERT INTO dbo.[matches] "
                + "(season_id, group_id, venue_id, home_team_id, away_team_id, round_number, "
                + "stage, scheduled_at, status, match_phase, home_score, away_score, "
                + "penalty_home, penalty_away, result_type, winner_team_id, next_match_id, next_slot) "
                + "VALUES (?, ?, NULL, ?, ?, ?, ?, NULL, N'upcoming', NULL, NULL, NULL, NULL, NULL, N'normal', NULL, NULL, NULL)";

        int inserted = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (RoundRobinMatchDraft d : drafts) {
                ps.setLong(1, d.getSeasonId());
                if (d.getGroupId() != null) {
                    ps.setLong(2, d.getGroupId());
                } else {
                    ps.setNull(2, Types.BIGINT);
                }
                ps.setLong(3, d.getHomeTeamId());
                ps.setLong(4, d.getAwayTeamId());
                ps.setInt(5, d.getRoundNumber());
                ps.setString(6, d.getStage());
                ps.addBatch();
            }
            int[] counts = ps.executeBatch();
            for (int c : counts) {
                if (c > 0 || c == PreparedStatement.SUCCESS_NO_INFO) {
                    inserted++;
                }
            }
        }
        return inserted;
    }
}