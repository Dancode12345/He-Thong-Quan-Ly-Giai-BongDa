package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.PlayerDocument;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PlayerDocumentRepository {
    Optional<PlayerDocument> findById(long documentId) throws SQLException;
    List<PlayerDocument> findByPlayer(long playerId) throws SQLException;
    long insert(PlayerDocument document) throws SQLException;
    void verifyAndUpdateEligibility(long documentId, long playerId, String verifyStatus,
                                    long verifiedBy, LocalDateTime verifiedAt, boolean newEligible) throws SQLException;
}
