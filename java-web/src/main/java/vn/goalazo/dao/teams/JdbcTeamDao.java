package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcTeamDao implements TeamRepository {

    private static final String BASE_SELECT = """
        SELECT t.team_id, t.season_id, t.group_id, g.code AS group_code, t.coach_user_id,
               t.name, t.short_name, t.city, t.logo_url, t.home_color, t.away_color,
               t.coach_name, t.management_json, t.status, t.review_note
        FROM dbo.[teams] t
        LEFT JOIN dbo.[groups] g ON g.group_id = t.group_id
        """;

    @Override
    public Optional<SeasonRegistrationInfo> findSeasonInfo(long seasonId) throws SQLException {
        String sql = """
            SELECT season_id, competition_id, name, players_per_side, status, registration_closed,
                   COALESCE(TRY_CONVERT(int,JSON_VALUE(s.competition_profile,'$.rosterLimit')),32) AS roster_limit,
                   CASE WHEN EXISTS(SELECT 1 FROM dbo.matches m WHERE m.season_id=s.season_id) THEN 1 ELSE 0 END AS has_fixtures
            FROM dbo.[seasons] s
            WHERE season_id = ?
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new SeasonRegistrationInfo(
                    rs.getLong("season_id"),
                    rs.getLong("competition_id"),
                    rs.getString("name"),
                    rs.getInt("players_per_side"),
                    rs.getString("status"),
                    rs.getBoolean("registration_closed"),rs.getInt("roster_limit"),rs.getBoolean("has_fixtures")
                ));
            }
        }
    }

    @Override
    public Optional<Team> findById(long teamId) throws SQLException {
        String sql = BASE_SELECT + " WHERE t.team_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, teamId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapTeam(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Team> findBySeason(long seasonId, String statusFilter) throws SQLException {
        boolean hasStatus = statusFilter != null && !statusFilter.isBlank();
        String sql = BASE_SELECT + (hasStatus
            ? " WHERE t.season_id = ? AND t.status = ? ORDER BY g.sort_order, t.name"
            : " WHERE t.season_id = ? ORDER BY g.sort_order, t.name");
        List<Team> teams = new ArrayList<>();
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setMaxRows(500);
            ps.setLong(1, seasonId);
            if (hasStatus) {
                ps.setString(2, statusFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    teams.add(mapTeam(rs));
                }
            }
        }
        return teams;
    }

    @Override
    public boolean existsNameInSeason(long seasonId, String name, Long excludeTeamId) throws SQLException {
        String sql = excludeTeamId == null
            ? "SELECT 1 FROM dbo.[teams] WHERE season_id = ? AND LOWER(LTRIM(RTRIM(name))) = LOWER(LTRIM(RTRIM(?)))"
            : "SELECT 1 FROM dbo.[teams] WHERE season_id = ? AND LOWER(LTRIM(RTRIM(name))) = LOWER(LTRIM(RTRIM(?))) AND team_id <> ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);
            ps.setString(2, name);
            if (excludeTeamId != null) {
                ps.setLong(3, excludeTeamId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void validateManagementJson(String value)throws SQLException{
        if(value==null)return;
        try(var lease=TeamsJdbc.open();var p=lease.connection().prepareStatement("SELECT ISJSON(?,OBJECT)+ISJSON(?,ARRAY)")){
            p.setNString(1,value);p.setNString(2,value);try(var r=p.executeQuery()){if(!r.next()||r.getInt(1)!=1)throw new IllegalArgumentException("Thông tin ban huấn luyện không phải JSON hợp lệ.");}
        }
    }
    @Override
    public long insert(Team team) throws SQLException {
        validateManagementJson(team.getManagementJson());
        String sql = """
            INSERT INTO dbo.[teams]
                (season_id, group_id, coach_user_id, name, short_name, city, logo_url,
                 home_color, away_color, coach_name, management_json, status, review_note)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open();
             PreparedStatement ps = lease.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, team.getSeasonId());
            setNullableLong(ps, 2, team.getGroupId());
            setNullableLong(ps, 3, team.getCoachUserId());
            ps.setString(4, team.getName());
            ps.setString(5, team.getShortName());
            ps.setString(6, team.getCity());
            ps.setString(7, team.getLogoUrl());
            ps.setString(8, team.getHomeColor());
            ps.setString(9, team.getAwayColor());
            ps.setString(10, team.getCoachName());
            ps.setString(11, team.getManagementJson());
            ps.setString(12, team.getStatus());
            ps.setString(13, team.getReviewNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("Failed to retrieve generated team_id.");
        }
    }

    @Override
    public void updateReviewStatus(long teamId, String status, String reviewNote) throws SQLException {
        String sql = "UPDATE dbo.[teams] SET status = ?, review_note = ?, group_id=CASE WHEN ?='approved' THEN group_id ELSE NULL END WHERE team_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setString(1, status);
            ps.setString(2, reviewNote);
            ps.setString(3,status);
            ps.setLong(4, teamId);
            ps.executeUpdate();
        }
    }

    @Override
    public void updateClubProfile(long teamId, String shortName, String city, String homeColor,
                                  String awayColor, String coachName, String managementJson) throws SQLException {
        validateManagementJson(managementJson);
        String sql = """
            UPDATE dbo.[teams]
            SET short_name = ?, city = ?, home_color = ?, away_color = ?, coach_name = ?, management_json = ?
            WHERE team_id = ?
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setString(1, shortName);
            ps.setString(2, city);
            ps.setString(3, homeColor);
            ps.setString(4, awayColor);
            ps.setString(5, coachName);
            ps.setString(6, managementJson);
            ps.setLong(7, teamId);
            ps.executeUpdate();
        }
    }

    @Override
    public void setSeasonRegistrationClosed(long seasonId, boolean closed) throws SQLException {
        String sql = "UPDATE dbo.[seasons] SET registration_closed = ?, registration_online=0 WHERE season_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setBoolean(1, closed);
            ps.setLong(2, seasonId);
            ps.executeUpdate();
        }
    }

    private static Team mapTeam(ResultSet rs) throws SQLException {
        long groupIdVal = rs.getLong("group_id");
        Long groupId = rs.wasNull() ? null : groupIdVal;
        long coachUserVal = rs.getLong("coach_user_id");
        Long coachUserId = rs.wasNull() ? null : coachUserVal;
        return new Team(
            rs.getLong("team_id"),
            rs.getLong("season_id"),
            groupId,
            rs.getString("group_code"),
            coachUserId,
            rs.getString("name"),
            rs.getString("short_name"),
            rs.getString("city"),
            rs.getString("logo_url"),
            rs.getString("home_color"),
            rs.getString("away_color"),
            rs.getString("coach_name"),
            rs.getString("management_json"),
            rs.getString("status"),
            rs.getString("review_note")
        );
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, value);
        }
    }
}
