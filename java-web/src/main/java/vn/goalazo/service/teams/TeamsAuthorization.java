package vn.goalazo.service.teams;

import vn.goalazo.model.teams.MatchContext;
import vn.goalazo.model.teams.SeasonRegistrationInfo;
import vn.goalazo.model.teams.Team;
import vn.goalazo.model.teams.TeamsActor;

/**
 * Centralized server-side authorization checks for package teams.
 */
final class TeamsAuthorization {
    private TeamsAuthorization() {}

    static void requireAuthenticated(TeamsActor actor) {
        if (actor == null || actor.getUserId() <= 0 || actor.getRole() == null || actor.getRole().isBlank()) {
            throw new SecurityException("Yêu cầu đăng nhập trước khi thực hiện thao tác.");
        }
    }

    static void requireOrganizerInSeason(TeamsActor actor, SeasonRegistrationInfo season) {
        requireAuthenticated(actor);
        if (!actor.isOrganizer() || !actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())) {
            throw new SecurityException("Chỉ Ban tổ chức/Admin trong phạm vi mùa giải mới có quyền thực hiện thao tác này.");
        }
    }

    static void requireTeamManager(TeamsActor actor, Team team, SeasonRegistrationInfo season) {
        requireAuthenticated(actor);
        if (actor.isOrganizer() && actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())) {
            return;
        }
        if (actor.isCoach()
                && actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())
                && team.getCoachUserId() != null
                && team.getCoachUserId().longValue() == actor.getUserId()) {
            return;
        }
        throw new SecurityException("Bạn chỉ có quyền thao tác trên đội bóng do mình phụ trách trong mùa giải này.");
    }

    static void requireLineupApprover(TeamsActor actor, MatchContext match, SeasonRegistrationInfo season) {
        requireAuthenticated(actor);
        if (actor.isOrganizer() && actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())) {
            return;
        }
        if (actor.isReferee()
                && actor.hasSeasonScope(season.getSeasonId(), season.getCompetitionId())
                && match.isRefereeAssigned(actor.getUserId())) {
            return;
        }
        throw new SecurityException("Chỉ Ban tổ chức hoặc trọng tài được phân công trận đấu mới có quyền duyệt đội hình.");
    }
}
