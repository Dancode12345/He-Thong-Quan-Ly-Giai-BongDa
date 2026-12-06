package vn.goalazo.dao.news;

public final class NewsDao {
    private NewsDao() {}
    public static final String PUBLIC_LIST = """
        SELECT title,category,DATE_FORMAT(published_at,'%d/%m/%Y'),content
        FROM news WHERE season_id=? AND status='published' AND published_at<=CURRENT_TIMESTAMP
        ORDER BY published_at DESC,news_id DESC
        """;
}
