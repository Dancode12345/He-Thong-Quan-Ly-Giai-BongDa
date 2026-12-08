package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.Player;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PlayerRepository {
    Optional<Player> findById(long playerId) throws SQLException;
    List<Player> findByTeam(long teamId, boolean eligibleOnly) throws SQLException;
    int countEligibleWithJersey(long teamId) throws SQLException;
    boolean existsJerseyInTeam(long teamId, int jerseyNumber, Long excludePlayerId) throws SQLException;
    long insert(Player player) throws SQLException;
    void update(Player player) throws SQLException;
    void updateJerseyNumber(long playerId, Integer jerseyNumber) throws SQLException;
    void swapJerseyNumbers(long teamId, long playerAId, Integer jerseyA, long playerBId, Integer jerseyB) throws SQLException;
    void updateEligible(long playerId, boolean eligible) throws SQLException;
    void delete(long playerId) throws SQLException;
}
