package vn.goalazo.model.teams;

import java.util.Set;

/**
 * Authenticated user context for server-side authorization checks in the teams package.
 * Designed to integrate cleanly once MOD-08-01 / MOD-01-03 auth filters populate session attributes.
 */
public final class TeamsActor {
    public static final String ROLE_SUPER_ADMIN = "super_admin";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_SECRETARY = "secretary";
    public static final String ROLE_REFEREE = "referee";
    public static final String ROLE_COACH = "coach";

    private static final Set<String> ORGANIZER_ROLES = Set.of(ROLE_SUPER_ADMIN, ROLE_ADMIN, ROLE_SECRETARY);

    private final long userId;
    private final String role;
    private final Long competitionId;
    private final Long seasonId;

    public TeamsActor(long userId, String role, Long competitionId, Long seasonId) {
        this.userId = userId;
        this.role = role;
        this.competitionId = competitionId;
        this.seasonId = seasonId;
    }

    public long getUserId() { return userId; }
    public String getRole() { return role; }
    public Long getCompetitionId() { return competitionId; }
    public Long getSeasonId() { return seasonId; }

    public boolean isSuperAdmin() {
        return ROLE_SUPER_ADMIN.equals(role);
    }

    public boolean isOrganizer() {
        return role != null && ORGANIZER_ROLES.contains(role);
    }

    public boolean isCoach() {
        return ROLE_COACH.equals(role);
    }

    public boolean isReferee() {
        return ROLE_REFEREE.equals(role);
    }

    /**
     * Checks whether this actor has authority within the given season (and optionally competition).
     * Super admin has global scope; scoped roles must match the target season when seasonId is bound.
     */
    public boolean hasSeasonScope(long targetSeasonId, Long targetCompetitionId) {
        if (isSuperAdmin()) {
            return true;
        }
        if (seasonId != null) {
            return seasonId.longValue() == targetSeasonId && (competitionId==null||competitionId.equals(targetCompetitionId));
        }
        if (competitionId != null && targetCompetitionId != null) {
            return competitionId.longValue() == targetCompetitionId.longValue();
        }
        return false;
    }
}
