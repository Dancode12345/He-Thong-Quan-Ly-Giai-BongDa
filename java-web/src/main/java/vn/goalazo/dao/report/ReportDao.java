
package vn.goalazo.dao.reports;

import vn.goalazo.config.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class ReportDao {

    public record Summary(
            String seasonName,
            int totalTeams,
            int totalMatches,
            int finishedMatches) {}

    public record MatchRow(
            String date,
            String homeTeam,
            int homeScore,
            int awayScore,
            String awayTeam,
            String stage,
            String resultType) {}

    public record PlayerRow(
            String playerName,
            String teamName,
            int goals,
            int assists) {}

    public Summary getSummary(long seasonId) throws SQLException {
        String sql = """
            SELECT CONCAT(c.name, N' - ', s.name) AS season_name,
                   (SELECT COUNT(*)
                    FROM dbo.[teams] t
                    WHERE t.season_id = s.season_id
                      AND t.status = 'approved') AS total_teams,
                   (SELECT COUNT(*)
                    FROM dbo.[matches] m
                    WHERE m.season_id = s.season_id
                      AND m.status <> 'cancelled') AS total_matches,
                   (SELECT COUNT(*)
                    FROM dbo.[matches] m
                    WHERE m.season_id = s.season_id
                      AND m.status = 'finished') AS finished_matches
            FROM dbo.[seasons] s
            JOIN dbo.[competitions] c
              ON c.competition_id = s.competition_id
            WHERE s.season_id = ?
              AND s.status IN ('scheduled','ongoing','finished')
              AND COALESCE(s.is_published,1)=1 AND s.is_demo=0
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException(
                            "Không tìm thấy mùa giải hoặc mùa giải chưa công bố.");
                }

                return new Summary(
                        rs.getString("season_name"),
                        rs.getInt("total_teams"),
                        rs.getInt("total_matches"),
                        rs.getInt("finished_matches"));
            }
        }
    }

    public List<MatchRow> getMatches(long seasonId)
            throws SQLException {

        String sql = """
            SELECT
                CONVERT(nvarchar(10), m.scheduled_at, 103) AS match_date,
                h.name AS home_team,
                m.home_score,
                m.away_score,
                a.name AS away_team,
                m.stage,
                m.result_type
            FROM dbo.[matches] m
            JOIN dbo.[teams] h
              ON h.team_id = m.home_team_id
             AND h.season_id=m.season_id AND h.status = 'approved'
            JOIN dbo.[teams] a
              ON a.team_id = m.away_team_id
             AND a.season_id=m.season_id AND a.status = 'approved'
            WHERE m.season_id = ?
              AND EXISTS (SELECT 1 FROM dbo.seasons s WHERE s.season_id=m.season_id AND s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0)
              AND m.status = 'finished'
            ORDER BY m.scheduled_at, m.match_id
            """;

        List<MatchRow> rows = new ArrayList<>();

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new MatchRow(
                            rs.getString("match_date"),
                            rs.getString("home_team"),
                            rs.getInt("home_score"),
                            rs.getInt("away_score"),
                            rs.getString("away_team"),
                            rs.getString("stage"),
                            rs.getString("result_type")));
                }
            }
        }

        return rows;
    }

    public List<PlayerRow> getPlayerStatistics(long seasonId)
            throws SQLException {

        String sql = """
            SELECT p.full_name AS player_name,
                   t.name AS team_name,
                   SUM(CASE
                       WHEN e.event_type = 'goal'
                        AND e.player_id = p.player_id
                       THEN 1 ELSE 0 END) AS goals,
                   SUM(CASE
                       WHEN e.event_type = 'goal'
                        AND e.assist_player_id = p.player_id
                       THEN 1 ELSE 0 END) AS assists
            FROM dbo.[match_events] e
            JOIN dbo.[matches] m
              ON m.match_id = e.match_id
            JOIN dbo.[players] p
              ON p.player_id = e.player_id
              OR p.player_id = e.assist_player_id
            JOIN dbo.[teams] t
              ON t.team_id = p.team_id
             AND t.team_id = e.team_id
             AND t.season_id = m.season_id
             AND t.status = 'approved'
            WHERE m.season_id = ?
              AND EXISTS (SELECT 1 FROM dbo.seasons s WHERE s.season_id=m.season_id AND s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0)
              AND m.status = 'finished'
              AND e.is_valid = 1
              AND e.event_type = 'goal'
              AND (t.team_id = m.home_team_id
                   OR t.team_id = m.away_team_id)
            GROUP BY p.player_id, p.full_name, t.name
            ORDER BY goals DESC, assists DESC, p.full_name
            """;

        List<PlayerRow> rows = new ArrayList<>();

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new PlayerRow(
                            rs.getString("player_name"),
                            rs.getString("team_name"),
                            rs.getInt("goals"),
                            rs.getInt("assists")));
                }
            }
        }

        return rows;
    }
}
