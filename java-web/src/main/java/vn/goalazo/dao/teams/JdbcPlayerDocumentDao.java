package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.PlayerDocument;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcPlayerDocumentDao implements PlayerDocumentRepository {

    private static final String BASE_SELECT = """
        SELECT document_id, player_id, doc_type, private_file_key, verify_status, verified_by, verified_at
        FROM dbo.[player_documents]
        """;

    @Override
    public Optional<PlayerDocument> findById(long documentId) throws SQLException {
        String sql = BASE_SELECT + " WHERE document_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, documentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapDocument(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<PlayerDocument> findByPlayer(long playerId) throws SQLException {
        String sql = BASE_SELECT + " WHERE player_id = ? ORDER BY doc_type, document_id DESC";
        List<PlayerDocument> docs = new ArrayList<>();
        try (TeamsJdbc.Lease lease = TeamsJdbc.open(); PreparedStatement ps = lease.connection().prepareStatement(sql)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    docs.add(mapDocument(rs));
                }
            }
        }
        return docs;
    }

    @Override
    public long insert(PlayerDocument document) throws SQLException {
        String sql = """
            INSERT INTO dbo.[player_documents]
                (player_id, doc_type, private_file_key, verify_status, verified_by, verified_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        try (TeamsJdbc.Lease lease = TeamsJdbc.open();
             PreparedStatement ps = lease.connection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setQueryTimeout(10);
            ps.setLong(1, document.getPlayerId());
            ps.setString(2, document.getDocType());
            ps.setString(3, document.getPrivateFileKey());
            ps.setString(4, document.getVerifyStatus());
            if (document.getVerifiedBy() == null) {
                ps.setNull(5, Types.BIGINT);
            } else {
                ps.setLong(5, document.getVerifiedBy());
            }
            if (document.getVerifiedAt() == null) {
                ps.setNull(6, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(6, Timestamp.valueOf(document.getVerifiedAt()));
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new SQLException("Failed to retrieve generated document_id.");
        }
    }

    @Override
    public void verifyAndUpdateEligibility(long documentId, long playerId, String verifyStatus,
                                           long verifiedBy, LocalDateTime verifiedAt, boolean newEligible) throws SQLException {
        String updateDoc = """
            UPDATE dbo.[player_documents]
            SET verify_status = ?, verified_by = ?, verified_at = ?
            WHERE document_id = ? AND player_id = ?
            """;
        String updatePlayer = "UPDATE dbo.[players] SET eligible = ? WHERE player_id = ?";
        try (TeamsJdbc.Lease lease = TeamsJdbc.open()) {
            if (lease.owned()) lease.connection().setAutoCommit(false);
            try {
                try (PreparedStatement ps = lease.connection().prepareStatement(updateDoc)) {
                    ps.setQueryTimeout(10);
                    ps.setString(1, verifyStatus);
                    ps.setLong(2, verifiedBy);
                    ps.setTimestamp(3, Timestamp.valueOf(verifiedAt));
                    ps.setLong(4, documentId);
                    ps.setLong(5, playerId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = lease.connection().prepareStatement(updatePlayer)) {
                    ps.setQueryTimeout(10);
                    ps.setBoolean(1, newEligible);
                    ps.setLong(2, playerId);
                    ps.executeUpdate();
                }
                if (lease.owned()) lease.connection().commit();
            } catch (SQLException e) {
                if (lease.owned()) lease.connection().rollback();
                throw e;
            }
        }
    }

    private static PlayerDocument mapDocument(ResultSet rs) throws SQLException {
        long verifiedByVal = rs.getLong("verified_by");
        Long verifiedBy = rs.wasNull() ? null : verifiedByVal;
        Timestamp ts = rs.getTimestamp("verified_at");
        LocalDateTime verifiedAt = ts == null ? null : ts.toLocalDateTime();
        return new PlayerDocument(
            rs.getLong("document_id"),
            rs.getLong("player_id"),
            rs.getString("doc_type"),
            rs.getString("private_file_key"),
            rs.getString("verify_status"),
            verifiedBy,
            verifiedAt
        );
    }
}
