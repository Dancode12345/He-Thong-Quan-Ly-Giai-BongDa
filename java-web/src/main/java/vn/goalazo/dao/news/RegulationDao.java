package vn.goalazo.dao.news;

public final class RegulationDao {
    private RegulationDao() {}
    public static final String PUBLIC_LIST = """
        SELECT title,version,CONVERT(nvarchar(10),effective_at,103),content
        FROM dbo.[regulations] WHERE season_id=? AND status='published' AND (effective_at IS NULL OR effective_at<=CAST(CURRENT_TIMESTAMP AS date))
        ORDER BY title,[version] DESC
        """;
}
