package vn.goalazo.dao.teams;

import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface TeamRepository {
    Optional<SeasonRegistrationInfo> findSeasonInfo(long seasonId) throws SQLException;
    Optional<Team> findById(long teamId) throws SQLException;
    List<Team> findBySeason(long seasonId, String statusFilter) throws SQLException;
    boolean existsNameInSeason(long seasonId, String name, Long excludeTeamId) throws SQLException;
    long insert(Team team) throws SQLException;
    void updateReviewStatus(long teamId, String status, String reviewNote) throws SQLException;
    void updateClubProfile(long teamId, String shortName, String city, String homeColor,
                           String awayColor, String coachName, String managementJson) throws SQLException;
    void setSeasonRegistrationClosed(long seasonId, boolean closed) throws SQLException;
}
