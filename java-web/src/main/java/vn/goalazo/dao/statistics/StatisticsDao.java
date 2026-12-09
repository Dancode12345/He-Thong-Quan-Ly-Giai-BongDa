package vn.goalazo.dao.statistics;

import java.sql.*;
import java.util.*;
import vn.goalazo.config.Database;
import vn.goalazo.model.statistics.PlayerStat;

/** Official personal statistics. No own goals, void events, forfeits or penalty shootout kicks. */
public final class StatisticsDao {
    private StatisticsDao(){}
    private static final String CONTRIBUTIONS = """
        WITH valid_goals AS (
            SELECT e.player_id,e.assist_player_id,e.team_id
            FROM dbo.match_events e JOIN dbo.matches m ON m.match_id=e.match_id
            JOIN dbo.seasons s ON s.season_id=m.season_id
            JOIN dbo.teams t ON t.team_id=e.team_id AND t.season_id=m.season_id AND t.status='approved'
            JOIN dbo.players p ON p.player_id=e.player_id AND p.team_id=e.team_id
            LEFT JOIN dbo.match_reports r ON r.match_id=m.match_id
            WHERE m.season_id=? AND m.status='finished' AND m.result_type<>'forfeit'
              AND s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0
              AND (r.match_id IS NULL OR (r.is_locked=1 AND r.approved_at IS NOT NULL))
              AND e.is_valid=1 AND e.event_type='goal'
              AND e.team_id IN (m.home_team_id,m.away_team_id)
        ), contributions AS (
            SELECT player_id,team_id,CAST(1 AS bigint) AS goals,CAST(0 AS bigint) AS assists FROM valid_goals
            UNION ALL
            SELECT g.assist_player_id,g.team_id,CAST(0 AS bigint),CAST(1 AS bigint)
            FROM valid_goals g JOIN dbo.players a ON a.player_id=g.assist_player_id AND a.team_id=g.team_id
            WHERE g.assist_player_id<>g.player_id
        )
        """;
    public static final String TOTALS = CONTRIBUTIONS + """
        SELECT p.player_id,p.full_name,t.name AS team_name,SUM(c.goals) AS goals,SUM(c.assists) AS assists
        FROM contributions c JOIN dbo.players p ON p.player_id=c.player_id AND p.team_id=c.team_id
        JOIN dbo.teams t ON t.team_id=c.team_id
        GROUP BY p.player_id,p.full_name,t.name
        ORDER BY goals DESC,assists DESC,p.full_name,p.player_id
        """;
    // HomeServlet and the shared ReadDao require exactly four display columns.
    public static final String PUBLIC_LIST = CONTRIBUTIONS + """
        SELECT p.full_name,t.name AS team_name,SUM(c.goals) AS goals,SUM(c.assists) AS assists
        FROM contributions c JOIN dbo.players p ON p.player_id=c.player_id AND p.team_id=c.team_id
        JOIN dbo.teams t ON t.team_id=c.team_id
        GROUP BY p.player_id,p.full_name,t.name
        HAVING SUM(c.goals)>0
        ORDER BY goals DESC,assists DESC,p.full_name,p.player_id
        """;
    public static List<PlayerStat> totals(long season)throws SQLException{
        List<PlayerStat> rows=new ArrayList<>();
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement(TOTALS)){
            p.setLong(1,season);p.setQueryTimeout(15);
            try(ResultSet r=p.executeQuery()){while(r.next())rows.add(new PlayerStat(
                r.getLong("player_id"),r.getString("full_name"),r.getString("team_name"),r.getLong("goals"),r.getLong("assists")));}
        }
        return List.copyOf(rows);
    }
}
