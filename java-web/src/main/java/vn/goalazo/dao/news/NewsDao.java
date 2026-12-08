
package vn.goalazo.dao.news;

import vn.goalazo.config.Database;
import vn.goalazo.model.news.News;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class NewsDao {

    public NewsDao() {}

    // Truy vấn danh sách tin tức công khai, giữ lại để NewsServlet sử dụng.
    public static final String PUBLIC_LIST = """
        SELECT title,category,CONVERT(nvarchar(10),published_at,103),content,
        CASE WHEN image_url IN (
            N'/assets/portal/reference-demo/demo14-n01.svg',
            N'/assets/portal/reference-demo/demo14-n02.svg',
            N'/assets/portal/reference-demo/demo14-n03.svg',
            N'/assets/portal/reference-demo/demo14-n04.svg',
            N'/assets/portal/reference-demo/demo14-n05.svg',
            N'/assets/portal/reference-demo/demo14-n06.svg',
            N'/assets/portal/reference-demo/demo14-n07.svg',
            N'/assets/portal/reference-demo/demo14-n08.svg'
        ) THEN image_url ELSE NULL END
        FROM dbo.[news]
        WHERE season_id=? AND status='published'
        AND published_at<=CURRENT_TIMESTAMP
        ORDER BY published_at DESC,news_id DESC
        """;

    private static final String SELECT_COLUMNS =
        "news_id, season_id, author_id, title, slug, category, " +
        "content, image_url, status, published_at, updated_at";

    // Lấy toàn bộ tin tức.
    public List<News> findAll() throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS +
            " FROM dbo.news ORDER BY updated_at DESC, news_id DESC";

        List<News> newsList = new ArrayList<>();

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setMaxRows(500);
            statement.setQueryTimeout(10);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    newsList.add(mapNews(rs));
                }
            }
        }

        return newsList;
    }

    // Tìm kiếm tin tức theo tiêu đề.
    public List<News> searchByTitle(String keyword) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS +
            " FROM dbo.news WHERE title LIKE ? " +
            " ORDER BY updated_at DESC, news_id DESC";

        List<News> newsList = new ArrayList<>();

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(
                1, "%" + (keyword == null ? "" : keyword.trim()) + "%"
            );

            statement.setMaxRows(500);
            statement.setQueryTimeout(10);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    newsList.add(mapNews(rs));
                }
            }
        }

        return newsList;
    }

    // Tìm một tin tức theo ID.
    public News findById(long newsId) throws SQLException {
        String sql = "SELECT " + SELECT_COLUMNS +
            " FROM dbo.news WHERE news_id = ?";

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, newsId);
            statement.setQueryTimeout(10);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapNews(rs);
                }
            }
        }

        return null;
    }

    // Thêm tin tức mới và trả về ID vừa tạo.
    public long insert(News news) throws SQLException {
        String sql = """
            INSERT INTO dbo.news
            (season_id, author_id, title, slug, category, content,
             image_url, status, published_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?,
                CASE WHEN ? = 'published'
                     THEN SYSDATETIME() ELSE NULL END,
                SYSDATETIME())
            """;

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS)) {

            setNullableLong(statement, 1, news.getSeasonId());
            setNullableLong(statement, 2, news.getAuthorId());

            statement.setString(3, news.getTitle());
            statement.setString(4, news.getSlug());
            statement.setString(5, news.getCategory());
            statement.setString(6, news.getContent());
            statement.setString(7, news.getImageUrl());
            statement.setString(8, news.getStatus());
            statement.setString(9, news.getStatus());

            if (statement.executeUpdate() == 0) {
                throw new SQLException("Không thể thêm tin tức.");
            }

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException("Không lấy được ID tin tức vừa tạo.");
    }

    // Cập nhật nội dung tin tức.
    public boolean update(News news) throws SQLException {
        String sql = """
            UPDATE dbo.news SET
                season_id = ?,
                author_id = ?,
                title = ?,
                slug = ?,
                category = ?,
                content = ?,
                image_url = ?,
                status = ?,
                published_at = CASE
                    WHEN ? = 'published'
                    THEN COALESCE(published_at, SYSDATETIME())
                    ELSE published_at
                END,
                updated_at = SYSDATETIME()
            WHERE news_id = ?
            """;

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            setNullableLong(statement, 1, news.getSeasonId());
            setNullableLong(statement, 2, news.getAuthorId());

            statement.setString(3, news.getTitle());
            statement.setString(4, news.getSlug());
            statement.setString(5, news.getCategory());
            statement.setString(6, news.getContent());
            statement.setString(7, news.getImageUrl());
            statement.setString(8, news.getStatus());
            statement.setString(9, news.getStatus());
            statement.setLong(10, news.getNewsId());

            return statement.executeUpdate() > 0;
        }
    }

    // Thay đổi trạng thái tin tức.
    public boolean updateStatus(long newsId, String status)
            throws SQLException {

        String sql = """
            UPDATE dbo.news SET
                status = ?,
                published_at = CASE
                    WHEN ? = 'published'
                    THEN COALESCE(published_at, SYSDATETIME())
                    ELSE published_at
                END,
                updated_at = SYSDATETIME()
            WHERE news_id = ?
            """;

        try (Connection connection = Database.open();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setString(2, status);
            statement.setLong(3, newsId);

            return statement.executeUpdate() > 0;
        }
    }

    // Chuyển dữ liệu ResultSet thành đối tượng News.
    private News mapNews(ResultSet rs) throws SQLException {
        News news = new News();

        news.setNewsId(rs.getLong("news_id"));

        long seasonId = rs.getLong("season_id");
        news.setSeasonId(rs.wasNull() ? null : seasonId);

        long authorId = rs.getLong("author_id");
        news.setAuthorId(rs.wasNull() ? null : authorId);

        news.setTitle(rs.getString("title"));
        news.setSlug(rs.getString("slug"));
        news.setCategory(rs.getString("category"));
        news.setContent(rs.getString("content"));
        news.setImageUrl(rs.getString("image_url"));
        news.setStatus(rs.getString("status"));

        Timestamp publishedAt = rs.getTimestamp("published_at");
        if (publishedAt != null) {
            news.setPublishedAt(publishedAt.toLocalDateTime());
        }

        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            news.setUpdatedAt(updatedAt.toLocalDateTime());
        }

        return news;
    }

    // Gán giá trị BIGINT hoặc NULL cho PreparedStatement.
    private void setNullableLong(
            PreparedStatement statement,
            int index,
            Long value
    ) throws SQLException {

        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
     public Long findCompetitionIdBySeason(long seasonId)
            throws SQLException {
        String sql = """
            SELECT competition_id
            FROM dbo.seasons
            WHERE season_id = ?
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("competition_id");
                }
                return null;
            }
        }
    }
}
