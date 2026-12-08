package vn.goalazo.dao.news;

public final class NewsDao {
    private NewsDao() {}
    public static final String PUBLIC_LIST = """
        SELECT title,category,CONVERT(nvarchar(10),published_at,103),content,
        CASE WHEN image_url IN (N'/assets/portal/reference-demo/demo14-n01.svg',N'/assets/portal/reference-demo/demo14-n02.svg',N'/assets/portal/reference-demo/demo14-n03.svg',N'/assets/portal/reference-demo/demo14-n04.svg',N'/assets/portal/reference-demo/demo14-n05.svg',N'/assets/portal/reference-demo/demo14-n06.svg',N'/assets/portal/reference-demo/demo14-n07.svg',N'/assets/portal/reference-demo/demo14-n08.svg') THEN image_url ELSE NULL END
        FROM dbo.[news] WHERE season_id=? AND status='published' AND published_at<=CURRENT_TIMESTAMP
        ORDER BY published_at DESC,news_id DESC
        """;
}
