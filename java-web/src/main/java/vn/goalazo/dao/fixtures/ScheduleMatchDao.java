package vn.goalazo.dao.fixtures;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.goalazo.model.fixtures.ScheduleMatchItem;

public class ScheduleMatchDao {

    public Map<Long, String> findActiveVenues(Connection conn) throws SQLException {
        String sql = "SELECT venue_id, name FROM dbo.[venues] WHERE is_active = 1 ORDER BY name ASC, venue_id ASC";
        Map<Long, String> venues = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                venues.put(rs.getLong("venue_id"), rs.getString("name"));
            }
        }
        return venues;
    }

    public Long findVenueIdByName(Connection conn, String venueName) throws SQLException {
        String sql = "SELECT TOP 1 venue_id FROM dbo.[venues] WHERE LOWER(LTRIM(RTRIM(name))) = LOWER(LTRIM(RTRIM(?)))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, venueName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("venue_id") : null;
            }
        }
    }

    public long insertVenue(Connection conn, String venueName) throws SQLException {
        String sql = "INSERT INTO dbo.[venues] (name, is_active) VALUES (?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, venueName);
            int affected = ps.executeUpdate();
            if (affected <= 0) {
                throw new SQLException("Không thể thêm sân thi đấu mới");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("Không lấy được venue_id sau khi thêm sân");
        }
    }

    public List<ScheduleMatchItem> findMatchesBySeason(Connection conn, long seasonId) throws SQLException {
        return findMatchesForConflict(conn, seasonId, null);
    }
    public List<ScheduleMatchItem> findMatchesForConflict(Connection conn, long seasonId, Long venueId) throws SQLException {
        String sql = "SELECT m.match_id, m.season_id, m.group_id, g.code AS group_code, g.name AS group_name, "
                + "m.venue_id, v.name AS venue_name, "
                + "m.home_team_id, ht.name AS home_team_name, "
                + "m.away_team_id, at.name AS away_team_name, "
                + "m.round_number, m.stage, m.scheduled_at, m.status "
                + "FROM dbo.[matches] m "
                + "LEFT JOIN dbo.[groups] g ON g.group_id = m.group_id AND g.season_id = m.season_id "
                + "LEFT JOIN dbo.[venues] v ON v.venue_id = m.venue_id "
                + "LEFT JOIN dbo.[teams] ht ON ht.team_id = m.home_team_id AND ht.season_id = m.season_id "
                + "LEFT JOIN dbo.[teams] at ON at.team_id = m.away_team_id AND at.season_id = m.season_id "
                + (venueId == null ? "WHERE m.season_id = ? " : "WHERE (m.season_id = ? OR m.venue_id = ?) ")
                + "ORDER BY CASE WHEN m.round_number IS NULL THEN 999999 ELSE m.round_number END ASC, "
                + "m.match_id ASC";

        List<ScheduleMatchItem> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, seasonId);
            if (venueId != null) ps.setLong(2, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ScheduleMatchItem item = new ScheduleMatchItem();
                    item.setMatchId(rs.getLong("match_id"));
                    item.setSeasonId(rs.getLong("season_id"));

                    long gid = rs.getLong("group_id");
                    item.setGroupId(rs.wasNull() ? null : gid);
                    item.setGroupCode(rs.getString("group_code"));
                    item.setGroupName(rs.getString("group_name"));

                    long vid = rs.getLong("venue_id");
                    item.setVenueId(rs.wasNull() ? null : vid);
                    item.setVenueName(rs.getString("venue_name"));

                    long htid = rs.getLong("home_team_id");
                    item.setHomeTeamId(rs.wasNull() ? null : htid);
                    item.setHomeTeamName(rs.getString("home_team_name"));

                    long atid = rs.getLong("away_team_id");
                    item.setAwayTeamId(rs.wasNull() ? null : atid);
                    item.setAwayTeamName(rs.getString("away_team_name"));

                    int rnd = rs.getInt("round_number");
                    item.setRoundNumber(rs.wasNull() ? null : rnd);

                    item.setStage(rs.getString("stage"));

                    Timestamp ts = rs.getTimestamp("scheduled_at");
                    item.setScheduledAt(ts != null ? ts.toLocalDateTime() : null);

                    item.setStatus(rs.getString("status"));
                    list.add(item);
                }
            }
        }
        return list;
    }

    public boolean updateMatchSchedule(
            Connection conn,
            long seasonId,
            long matchId,
            Long venueId,
            LocalDateTime scheduledAt,
            String status) throws SQLException {
        String sql = "UPDATE dbo.[matches] "
                + "SET venue_id = ?, scheduled_at = ?, status = ? "
                + "WHERE match_id = ? AND season_id = ? AND status = N'upcoming'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (venueId != null) {
                ps.setLong(1, venueId);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            if (scheduledAt != null) {
                ps.setTimestamp(2, Timestamp.valueOf(scheduledAt));
            } else {
                ps.setNull(2, Types.TIMESTAMP);
            }
            ps.setString(3, status);
            ps.setLong(4, matchId);
            ps.setLong(5, seasonId);
            return ps.executeUpdate() > 0;
        }
    }
}
