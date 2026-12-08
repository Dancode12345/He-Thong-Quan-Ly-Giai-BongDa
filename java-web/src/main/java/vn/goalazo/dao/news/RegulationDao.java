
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

    public List<Regulation> findBySeason(long seasonId,String keyword)throws SQLException {
        String sql="SELECT regulation_id,season_id,title,content,attachment_url,version,effective_at,status,updated_by FROM dbo.regulations WHERE season_id=? AND title LIKE ? ORDER BY regulation_id DESC";
        List<Regulation> result=new ArrayList<>();
        try(Connection c=Database.open();PreparedStatement p=c.prepareStatement(sql)){
            p.setLong(1,seasonId);p.setString(2,"%"+(keyword==null?"":keyword.trim())+"%");
            p.setMaxRows(500);p.setQueryTimeout(10);
            try(ResultSet r=p.executeQuery()){while(r.next())result.add(mapRegulation(r));}
        }
        return result;
    }

    public Regulation findById(Connection conn,long seasonId,long regulationId)
            throws SQLException {

        String sql = """
            SELECT regulation_id, season_id, title, content,
                   attachment_url, version, effective_at,
                   status, updated_by
            FROM dbo.[regulations]
            WHERE regulation_id = ? AND season_id = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setLong(1, regulationId);
            ps.setLong(2,seasonId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRegulation(rs) : null;
            }
        }
    }

    public long insert(Connection conn,Regulation regulation) throws SQLException {
        String sql = """
            INSERT INTO dbo.[regulations]
                (season_id, title, content, attachment_url,
                 version, effective_at, status, updated_by)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = conn.prepareStatement(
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

    public boolean update(Connection conn,Regulation regulation) throws SQLException {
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
            WHERE regulation_id = ? AND season_id = ? AND status <> 'published'
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            bindRegulation(ps, regulation);
            ps.setLong(9, regulation.getRegulationId());
            ps.setLong(10,regulation.getSeasonId());

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(Connection conn,long seasonId,long regulationId,String status,long actorId)
            throws SQLException {

        String sql = """
            UPDATE dbo.[regulations]
            SET status = ?, updated_by = ?, effective_at = CASE WHEN ? = 'published' THEN COALESCE(effective_at, CAST(CURRENT_TIMESTAMP AS date)) ELSE effective_at END
            WHERE regulation_id = ? AND season_id = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setQueryTimeout(10);
            ps.setString(1, status);
            ps.setLong(2,actorId);
            ps.setString(3,status);
            ps.setLong(4,regulationId);
            ps.setLong(5,seasonId);

            return ps.executeUpdate() > 0;
        }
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
