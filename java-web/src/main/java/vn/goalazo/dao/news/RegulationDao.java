
package vn.goalazo.dao.news;

import vn.goalazo.config.Database;
import vn.goalazo.model.news.Regulation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public final class RegulationDao {

    public static final String PUBLIC_LIST = """
        SELECT title, version,
               CONVERT(nvarchar(10), effective_at, 103),
               content
        FROM dbo.[regulations]
        WHERE season_id = ?
          AND status = 'published'
          AND (effective_at IS NULL
               OR effective_at <= CAST(CURRENT_TIMESTAMP AS date))
        ORDER BY title, [version] DESC
        """;

    public RegulationDao() {
    }

    public List<Regulation> findAll() throws SQLException {
        String sql = """
            SELECT regulation_id, season_id, title, content,
                   attachment_url, version, effective_at,
                   status, updated_by
            FROM dbo.[regulations]
            ORDER BY regulation_id DESC
            """;

        List<Regulation> result = new ArrayList<>();

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRegulation(rs));
                }
            }
        }

        return result;
    }

    public List<Regulation> searchByTitle(String keyword)
            throws SQLException {

        String sql = """
            SELECT regulation_id, season_id, title, content,
                   attachment_url, version, effective_at,
                   status, updated_by
            FROM dbo.[regulations]
            WHERE title LIKE ?
            ORDER BY regulation_id DESC
            """;

        List<Regulation> result = new ArrayList<>();

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setString(1, "%" + keyword.trim() + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRegulation(rs));
                }
            }
        }

        return result;
    }

    public Regulation findById(long regulationId)
            throws SQLException {

        String sql = """
            SELECT regulation_id, season_id, title, content,
                   attachment_url, version, effective_at,
                   status, updated_by
            FROM dbo.[regulations]
            WHERE regulation_id = ?
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, regulationId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRegulation(rs) : null;
            }
        }
    }

    public long insert(Regulation regulation) throws SQLException {
        String sql = """
            INSERT INTO dbo.[regulations]
                (season_id, title, content, attachment_url,
                 version, effective_at, status, updated_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setQueryTimeout(10);
            bindRegulation(ps, regulation);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    long id = rs.getLong(1);
                    regulation.setRegulationId(id);
                    return id;
                }
            }
        }

        throw new SQLException("Không lấy được regulation_id sau khi thêm.");
    }

    public boolean update(Regulation regulation) throws SQLException {
        String sql = """
            UPDATE dbo.[regulations]
            SET season_id = ?,
                title = ?,
                content = ?,
                attachment_url = ?,
                version = ?,
                effective_at = ?,
                status = ?,
                updated_by = ?
            WHERE regulation_id = ?
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            bindRegulation(ps, regulation);
            ps.setLong(9, regulation.getRegulationId());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(long regulationId, String status)
            throws SQLException {

        String sql = """
            UPDATE dbo.[regulations]
            SET status = ?
            WHERE regulation_id = ?
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setString(1, status);
            ps.setLong(2, regulationId);

            return ps.executeUpdate() > 0;
        }
    }

    public Long findCompetitionIdBySeason(long seasonId)
            throws SQLException {

        String sql = """
            SELECT competition_id
            FROM dbo.[seasons]
            WHERE season_id = ?
            """;

        try (Connection conn = Database.open();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    long id = rs.getLong("competition_id");
                    return rs.wasNull() ? null : id;
                }
            }
        }

        return null;
    }

    private void bindRegulation(
            PreparedStatement ps,
            Regulation regulation) throws SQLException {

        ps.setLong(1, regulation.getSeasonId());
        ps.setString(2, regulation.getTitle());

        if (regulation.getContent() == null) {
            ps.setNull(3, Types.NVARCHAR);
        } else {
            ps.setString(3, regulation.getContent());
        }

        if (regulation.getAttachmentUrl() == null
                || regulation.getAttachmentUrl().isBlank()) {
            ps.setNull(4, Types.NVARCHAR);
        } else {
            ps.setString(4, regulation.getAttachmentUrl());
        }

        ps.setInt(5, regulation.getVersion());

        if (regulation.getEffectiveAt() == null) {
            ps.setNull(6, Types.DATE);
        } else {
            ps.setDate(6, java.sql.Date.valueOf(
                    regulation.getEffectiveAt()));
        }

        ps.setString(7, regulation.getStatus());

        if (regulation.getUpdatedBy() == null) {
            ps.setNull(8, Types.BIGINT);
        } else {
            ps.setLong(8, regulation.getUpdatedBy());
        }
    }

    private Regulation mapRegulation(ResultSet rs)
            throws SQLException {

        Regulation regulation = new Regulation();

        regulation.setRegulationId(
                rs.getLong("regulation_id"));

        regulation.setSeasonId(
                rs.getLong("season_id"));

        regulation.setTitle(rs.getString("title"));
        regulation.setContent(rs.getString("content"));
        regulation.setAttachmentUrl(
                rs.getString("attachment_url"));

        regulation.setVersion(rs.getInt("version"));

        java.sql.Date effectiveAt =
                rs.getDate("effective_at");

        if (effectiveAt != null) {
            regulation.setEffectiveAt(
                    effectiveAt.toLocalDate());
        }

        regulation.setStatus(rs.getString("status"));

        long updatedBy = rs.getLong("updated_by");

        regulation.setUpdatedBy(
                rs.wasNull() ? null : updatedBy);

        return regulation;
    }
}
