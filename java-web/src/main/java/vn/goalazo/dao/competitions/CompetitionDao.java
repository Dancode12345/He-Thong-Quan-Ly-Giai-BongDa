package vn.goalazo.dao.competitions;

public final class CompetitionDao {
    private CompetitionDao() {}
    public static final String PUBLIC_LIST = """
        SELECT c.name,s.name,s.format,s.players_per_side,s.status
        FROM dbo.[competitions] c JOIN dbo.[seasons] s ON c.competition_id=s.competition_id
        WHERE s.status IN ('scheduled','ongoing','finished') AND COALESCE(s.is_published,1)=1 AND s.is_demo=0 ORDER BY s.start_date DESC,s.season_id DESC
        """;
}
