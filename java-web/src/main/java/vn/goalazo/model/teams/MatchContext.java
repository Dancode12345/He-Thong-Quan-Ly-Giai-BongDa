package vn.goalazo.model.teams;

import java.util.Set;

/**
 * Lightweight match metadata needed to validate MOD-03-04 match lineup registration and approval.
 */
public final class MatchContext {
    private final long matchId;
    private final long seasonId;
    private final Long homeTeamId;
    private final Long awayTeamId;
    private final String status;
    private final Set<Long> assignedRefereeUserIds;

    public MatchContext(long matchId, long seasonId, Long homeTeamId, Long awayTeamId,
                        String status, Set<Long> assignedRefereeUserIds) {
        this.matchId = matchId;
        this.seasonId = seasonId;
        this.homeTeamId = homeTeamId;
        this.awayTeamId = awayTeamId;
        this.status = status;
        this.assignedRefereeUserIds = assignedRefereeUserIds == null ? Set.of() : Set.copyOf(assignedRefereeUserIds);
    }

    public long getMatchId() { return matchId; }
    public long getSeasonId() { return seasonId; }
    public Long getHomeTeamId() { return homeTeamId; }
    public Long getAwayTeamId() { return awayTeamId; }
    public String getStatus() { return status; }
    public Set<Long> getAssignedRefereeUserIds() { return assignedRefereeUserIds; }

    public boolean includesTeam(long teamId) {
        return (homeTeamId != null && homeTeamId.longValue() == teamId)
            || (awayTeamId != null && awayTeamId.longValue() == teamId);
    }

    public boolean isRefereeAssigned(long userId) {
        return assignedRefereeUserIds.contains(userId);
    }
}
