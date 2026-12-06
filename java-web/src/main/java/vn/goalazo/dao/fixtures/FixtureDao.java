package vn.goalazo.dao.fixtures;

public final class FixtureDao {
    private FixtureDao() {}
    public static final String PUBLIC_LIST = """
        SELECT m.stage,h.name,a.name,DATE_FORMAT(m.scheduled_at,'%d/%m/%Y %H:%i'),v.name,m.status
        FROM matches m LEFT JOIN teams h ON h.team_id=m.home_team_id AND h.status='approved'
        LEFT JOIN teams a ON a.team_id=m.away_team_id AND a.status='approved'
        LEFT JOIN venues v ON v.venue_id=m.venue_id WHERE m.season_id=? AND m.status<>'cancelled'
        ORDER BY m.scheduled_at IS NULL,m.scheduled_at,m.match_id
        """;
}
