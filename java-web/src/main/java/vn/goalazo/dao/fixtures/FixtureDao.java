package vn.goalazo.dao.fixtures;

public final class FixtureDao {
    private FixtureDao() {}
    public static final String PUBLIC_LIST = """
        SELECT m.stage,h.name,a.name,CONVERT(nvarchar(10),m.scheduled_at,103) + N' ' + LEFT(CONVERT(nvarchar(8),m.scheduled_at,108),5),v.name,m.status
        FROM dbo.[matches] m LEFT JOIN dbo.[teams] h ON h.team_id=m.home_team_id AND h.status='approved'
        LEFT JOIN dbo.[teams] a ON a.team_id=m.away_team_id AND a.status='approved'
        LEFT JOIN dbo.[venues] v ON v.venue_id=m.venue_id WHERE m.season_id=? AND m.status<>'cancelled'
        ORDER BY CASE WHEN m.scheduled_at IS NULL THEN 1 ELSE 0 END,m.scheduled_at,m.match_id
        """;
}
