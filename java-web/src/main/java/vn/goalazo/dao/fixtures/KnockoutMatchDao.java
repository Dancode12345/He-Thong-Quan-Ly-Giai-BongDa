package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import vn.goalazo.model.fixtures.GroupDrawTeam;
import vn.goalazo.model.fixtures.KnockoutMatchDraft;

public class KnockoutMatchDao {

    public List<GroupDrawTeam> findApprovedTeamsBySeason(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT t.team_id, t.season_id, t.group_id, t.name, t.short_name, t.status, "
                + "g.code AS group_code, g.name AS group_name "
                + "FROM dbo.[teams] t "
                + "LEFT JOIN dbo.[groups] g ON g.group_id = t.group_id AND g.season_id = t.season_id "
                + "WHERE t.season_id = ? AND t.status = N'approved' "
                + "ORDER BY t.team_id ASC";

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

    public int countExistingKnockoutMatches(Connection conn, long seasonId) throws SQLException {
        String sql = "SELECT COUNT(1) FROM dbo.[matches] "
                + "WHERE season_id = ? AND stage IN (N'quarterfinal', N'semifinal', N'final')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public long insertMatch(Connection conn, KnockoutMatchDraft draft) throws SQLException {
        String sql = "INSERT INTO dbo.[matches] "
                + "(season_id, group_id, venue_id, home_team_id, away_team_id, round_number, "
                + "stage, scheduled_at, status, match_phase, home_score, away_score, "
                + "penalty_home, penalty_away, result_type, winner_team_id, next_match_id, next_slot) "
                + "VALUES (?, NULL, NULL, ?, ?, ?, ?, NULL, N'upcoming', NULL, NULL, NULL, NULL, NULL, N'normal', NULL, NULL, NULL)";

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, draft.getSeasonId());
            if (draft.getHomeTeamId() != null) {
                ps.setLong(2, draft.getHomeTeamId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            if (draft.getAwayTeamId() != null) {
                ps.setLong(3, draft.getAwayTeamId());
            } else {
                ps.setNull(3, Types.BIGINT);
            }
            ps.setInt(4, draft.getRoundNumber());
            ps.setString(5, draft.getStage());

            int affected = ps.executeUpdate();
            if (affected <= 0) {
                throw new SQLException("Không thể thêm trận knock-out stage=" + draft.getStage());
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("Không lấy được match_id sau khi thêm trận knock-out");
        }
    }

    public void updateNextMatchLink(Connection conn, long seasonId, long matchId, long nextMatchId, String nextSlot)
            throws SQLException {
        String sql = "UPDATE dbo.[matches] SET next_match_id = ?, next_slot = ? "
                + "WHERE match_id = ? AND season_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, nextMatchId);
            ps.setString(2, nextSlot);
            ps.setLong(3, matchId);
            ps.setLong(4, seasonId);
            ps.executeUpdate();
        }
    }
}