package vn.goalazo.dao.statistics;

public final class StatisticsDao {
    private StatisticsDao() {}
    public static final String PUBLIC_LIST = """
        SELECT p.full_name,t.name,
        SUM(CASE WHEN e.event_type='goal' AND e.player_id=p.player_id THEN 1 ELSE 0 END),
        SUM(CASE WHEN e.event_type='goal' AND e.assist_player_id=p.player_id THEN 1 ELSE 0 END)
        FROM dbo.[match_events] e JOIN dbo.[matches] m ON m.match_id=e.match_id
        JOIN dbo.[players] p ON (p.player_id=e.player_id OR p.player_id=e.assist_player_id)
        JOIN dbo.[teams] t ON t.team_id=p.team_id AND t.team_id=e.team_id AND t.season_id=m.season_id AND t.status='approved'
        WHERE m.season_id=? AND m.status='finished' AND e.is_valid=1 AND e.event_type='goal'
        AND (t.team_id=m.home_team_id OR t.team_id=m.away_team_id)
        GROUP BY p.player_id,p.full_name,t.name ORDER BY 3 DESC,4 DESC,p.full_name
        """;
}
