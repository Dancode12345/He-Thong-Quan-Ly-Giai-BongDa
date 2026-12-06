package vn.goalazo.dao.news;

public final class NewsDao {
    private NewsDao() {}
    public static final String PUBLIC_LIST = """
        SELECT title,category,CONVERT(nvarchar(10),published_at,103),content
        FROM dbo.[news] WHERE season_id=? AND status='published' AND published_at<=CURRENT_TIMESTAMP
        ORDER BY published_at DESC,news_id DESC
        """;
}
