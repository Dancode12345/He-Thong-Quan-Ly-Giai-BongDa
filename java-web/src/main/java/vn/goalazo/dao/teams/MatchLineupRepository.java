package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.MatchContext;
import vn.goalazo.model.teams.MatchLineupEntry;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MatchLineupRepository {
    Optional<MatchContext> findMatchContext(long matchId) throws SQLException;
    List<MatchLineupEntry> findByMatchAndTeam(long matchId, long teamId) throws SQLException;
    void replaceLineup(long matchId, long teamId, List<MatchLineupEntry> entries) throws SQLException;
    void approveLineup(long matchId, long teamId, long approvedBy, LocalDateTime approvedAt) throws SQLException;
}
