package vn.goalazo.dao.results;

public final class ResultDao {
    private ResultDao() {}
    public static final String PUBLIC_LIST = """
        SELECT h.name,CONCAT(m.home_score,' - ',m.away_score),a.name,m.stage,m.result_type
        FROM dbo.[matches] m JOIN dbo.[teams] h ON h.team_id=m.home_team_id AND h.status='approved'
        JOIN dbo.[teams] a ON a.team_id=m.away_team_id AND a.status='approved'
        WHERE m.season_id=? AND m.status='finished' ORDER BY m.scheduled_at DESC,m.match_id DESC
        """;
}
