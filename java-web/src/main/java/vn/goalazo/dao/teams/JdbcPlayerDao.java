package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.Player;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcPlayerDao implements PlayerRepository {

    private static final String BASE_SELECT = """
        SELECT player_id, team_id, full_name, birth_date, position, jersey_number, eligible, photo_url
        FROM dbo.[players]
        """;

    @Override
    public Optional<Player> findById(long playerId) throws SQLException {
        String sql = BASE_SELECT + " WHERE player_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPlayer(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Player> findByTeam(long teamId, boolean eligibleOnly) throws SQLException {
        String sql = BASE_SELECT + (eligibleOnly
            ? " WHERE team_id = ? AND eligible = 1 ORDER BY CASE WHEN jersey_number IS NULL THEN 1 ELSE 0 END, jersey_number, full_name"
            : " WHERE team_id = ? ORDER BY CASE WHEN jersey_number IS NULL THEN 1 ELSE 0 END, jersey_number, full_name");
        List<Player> players = new ArrayList<>();
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setMaxRows(500);
            ps.setLong(1, teamId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    players.add(mapPlayer(rs));
                }
            }
        }
        return players;
    }

    @Override
    public int countEligibleWithJersey(long teamId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM dbo.[players] WHERE team_id = ? AND eligible = 1 AND jersey_number IS NOT NULL";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, teamId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    @Override
    public boolean existsJerseyInTeam(long teamId, int jerseyNumber, Long excludePlayerId) throws SQLException {
        String sql = excludePlayerId == null
            ? "SELECT 1 FROM dbo.[players] WHERE team_id = ? AND jersey_number = ?"
            : "SELECT 1 FROM dbo.[players] WHERE team_id = ? AND jersey_number = ? AND player_id <> ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, teamId);
            ps.setInt(2, jerseyNumber);
            if (excludePlayerId != null) {
                ps.setLong(3, excludePlayerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public long insert(Player player) throws SQLException {
        String sql = """
            INSERT INTO dbo.[players]
                (team_id, full_name, birth_date, position, jersey_number, eligible, photo_url)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open();
             PreparedStatement ps = lease.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, player.getTeamId());
            ps.setString(2, player.getFullName());
            setNullableDate(ps, 3, player.getBirthDate());
            ps.setString(4, player.getPosition());
            setNullableInt(ps, 5, player.getJerseyNumber());
            ps.setBoolean(6, player.isEligible());
            ps.setString(7, player.getPhotoUrl());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("Failed to retrieve generated player_id.");
        }
    }

    @Override
    public void update(Player player) throws SQLException {
        String sql = """
            UPDATE dbo.[players]
            SET full_name = ?, birth_date = ?, position = ?, jersey_number = ?, photo_url = ?
            WHERE player_id = ?
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setString(1, player.getFullName());
            setNullableDate(ps, 2, player.getBirthDate());
            ps.setString(3, player.getPosition());
            setNullableInt(ps, 4, player.getJerseyNumber());
            ps.setString(5, player.getPhotoUrl());
            ps.setLong(6, player.getPlayerId());
            ps.executeUpdate();
        }
    }

    @Override
    public void updateJerseyNumber(long playerId, Integer jerseyNumber) throws SQLException {
        String sql = "UPDATE dbo.[players] SET jersey_number = ? WHERE player_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            setNullableInt(ps, 1, jerseyNumber);
            ps.setLong(2, playerId);
            ps.executeUpdate();
        }
    }

    @Override
    public void swapJerseyNumbers(long teamId, long playerAId, Integer jerseyA, long playerBId, Integer jerseyB) throws SQLException {
        String clearSql = "UPDATE dbo.[players] SET jersey_number = NULL WHERE player_id = ? AND team_id = ?";
        String setSql = "UPDATE dbo.[players] SET jersey_number = ? WHERE player_id = ? AND team_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open()) {
            if (lease.owned()) lease.connection().setAutoCommit(false);
            try {
                try (PreparedStatement clear = lease.connection().prepareStatement(clearSql)) {
                    clear.setQueryTimeout(10);
                    clear.setLong(1, playerAId);
                    clear.setLong(2, teamId);
                    clear.executeUpdate();
                }
                try (PreparedStatement setB = lease.connection().prepareStatement(setSql)) {
                    setB.setQueryTimeout(10);
                    setNullableInt(setB, 1, jerseyA);
                    setB.setLong(2, playerBId);
                    setB.setLong(3, teamId);
                    setB.executeUpdate();
                }
                try (PreparedStatement setA = lease.connection().prepareStatement(setSql)) {
                    setA.setQueryTimeout(10);
                    setNullableInt(setA, 1, jerseyB);
                    setA.setLong(2, playerAId);
                    setA.setLong(3, teamId);
                    setA.executeUpdate();
                }
                if (lease.owned()) lease.connection().commit();
            } catch (SQLException e) {
                if (lease.owned()) lease.connection().rollback();
                throw e;
            }
        }
    }

    @Override
    public void updateEligible(long playerId, boolean eligible) throws SQLException {
        String sql = "UPDATE dbo.[players] SET eligible = ? WHERE player_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setBoolean(1, eligible);
            ps.setLong(2, playerId);
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(long playerId) throws SQLException {
        String sql = "DELETE FROM dbo.[players] WHERE player_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, playerId);
            ps.executeUpdate();
        }
    }

    private static Player mapPlayer(ResultSet rs) throws SQLException {
        Date sqlDate = rs.getDate("birth_date");
        LocalDate birthDate = sqlDate == null ? null : sqlDate.toLocalDate();
        int jerseyVal = rs.getInt("jersey_number");
        Integer jersey = rs.wasNull() ? null : jerseyVal;
        return new Player(
            rs.getLong("player_id"),
            rs.getLong("team_id"),
            rs.getString("full_name"),
            birthDate,
            rs.getString("position"),
            jersey,
            rs.getBoolean("eligible"),
            rs.getString("photo_url")
        );
    }

    private static void setNullableDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(date));
        }
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TINYINT);
        } else {
            ps.setInt(index, value);
        }
    }
}
