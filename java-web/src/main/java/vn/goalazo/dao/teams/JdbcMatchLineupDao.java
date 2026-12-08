package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.MatchContext;
import vn.goalazo.model.teams.MatchLineupEntry;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public final class JdbcMatchLineupDao implements MatchLineupRepository {

    @Override
    public Optional<MatchContext> findMatchContext(long matchId) throws SQLException {
        String matchSql = """
            SELECT match_id, season_id, home_team_id, away_team_id, status
            FROM dbo.[matches]
            WHERE match_id = ?
            """;
        String officialsSql = """
            SELECT user_id
            FROM dbo.[match_officials]
            WHERE match_id = ? AND official_role IN ('referee', 'supervisor') AND status <> 'cancelled'
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(matchSql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, matchId);
            long seasonId;Long homeTeamId,awayTeamId;String status;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                seasonId = rs.getLong("season_id");
                long homeVal = rs.getLong("home_team_id");
                homeTeamId = rs.wasNull() ? null : homeVal;
                long awayVal = rs.getLong("away_team_id");
                awayTeamId = rs.wasNull() ? null : awayVal;
                status = rs.getString("status");
            }
                Set<Long> referees = new HashSet<>();
                try (PreparedStatement ops = lease.connection().prepareStatement(officialsSql)) {
                    ops.setQueryTimeout(10);
                    ops.setLong(1, matchId);
                    try (ResultSet ors = ops.executeQuery()) {
                        while (ors.next()) {
                            referees.add(ors.getLong("user_id"));
                        }
                    }
                }
                return Optional.of(new MatchContext(matchId, seasonId, homeTeamId, awayTeamId, status, referees));
        }
    }

    @Override
    public List<MatchLineupEntry> findByMatchAndTeam(long matchId, long teamId) throws SQLException {
        String sql = """
            SELECT ml.lineup_id, ml.match_id, ml.team_id, ml.player_id,
                   p.full_name, p.position, p.jersey_number,
                   ml.selection_type, ml.is_captain, ml.match_status,
                   ml.approved_by, ml.approved_at
            FROM dbo.[match_lineups] ml
            JOIN dbo.[players] p ON p.player_id = ml.player_id
            WHERE ml.match_id = ? AND ml.team_id = ?
            ORDER BY CASE ml.selection_type WHEN 'starter' THEN 0 ELSE 1 END,
                     p.jersey_number, p.full_name
            """;
        List<MatchLineupEntry> entries = new ArrayList<>();
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, matchId);
            ps.setLong(2, teamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int jerseyVal = rs.getInt("jersey_number");
                    Integer jersey = rs.wasNull() ? null : jerseyVal;
                    long approvedByVal = rs.getLong("approved_by");
                    Long approvedBy = rs.wasNull() ? null : approvedByVal;
                    Timestamp ts = rs.getTimestamp("approved_at");
                    LocalDateTime approvedAt = ts == null ? null : ts.toLocalDateTime();
                    entries.add(new MatchLineupEntry(
                        rs.getLong("lineup_id"),
                        rs.getLong("match_id"),
                        rs.getLong("team_id"),
                        rs.getLong("player_id"),
                        rs.getString("full_name"),
                        rs.getString("position"),
                        jersey,
                        rs.getString("selection_type"),
                        rs.getBoolean("is_captain"),
                        rs.getString("match_status"),
                        approvedBy,
                        approvedAt
                    ));
                }
            }
        }
        return entries;
    }

    @Override
    public void replaceLineup(long matchId, long teamId, List<MatchLineupEntry> entries) throws SQLException {
        String deleteSql = "DELETE FROM dbo.[match_lineups] WHERE match_id = ? AND team_id = ?";
        String insertSql = """
            INSERT INTO dbo.[match_lineups]
                (match_id, team_id, player_id, selection_type, is_captain, match_status)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open()) {
            if (lease.owned()) lease.connection().setAutoCommit(false);
            try {
                try (PreparedStatement del = lease.connection().prepareStatement(deleteSql)) {
                    del.setQueryTimeout(10);
                    del.setLong(1, matchId);
                    del.setLong(2, teamId);
                    del.executeUpdate();
                }
                try (PreparedStatement ins = lease.connection().prepareStatement(insertSql)) {
                    ins.setQueryTimeout(10);
                    for (MatchLineupEntry entry : entries) {
                        ins.setLong(1, matchId);
                        ins.setLong(2, teamId);
                        ins.setLong(3, entry.getPlayerId());
                        ins.setString(4, entry.getSelectionType());
                        ins.setBoolean(5, entry.isCaptain());
                        ins.setString(6, entry.getMatchStatus());
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
                if (lease.owned()) lease.connection().commit();
            } catch (SQLException e) {
                if (lease.owned()) lease.connection().rollback();
                throw e;
            }
        }
    }

    @Override
    public void approveLineup(long matchId, long teamId, long approvedBy, LocalDateTime approvedAt) throws SQLException {
        String sql = """
            UPDATE dbo.[match_lineups]
            SET approved_by = ?, approved_at = ?
            WHERE match_id = ? AND team_id = ?
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, approvedBy);
            ps.setTimestamp(2, Timestamp.valueOf(approvedAt));
            ps.setLong(3, matchId);
            ps.setLong(4, teamId);
            ps.executeUpdate();
        }
    }
}
