package vn.goalazo.dao.news;

public final class RegulationDao {
    private RegulationDao() {}
    public static final String PUBLIC_LIST = """
        SELECT title,version,DATE_FORMAT(effective_at,'%d/%m/%Y'),content
        FROM regulations WHERE season_id=? AND status='published' AND (effective_at IS NULL OR effective_at<=CURRENT_DATE)
        ORDER BY title,version DESC
        """;
}
