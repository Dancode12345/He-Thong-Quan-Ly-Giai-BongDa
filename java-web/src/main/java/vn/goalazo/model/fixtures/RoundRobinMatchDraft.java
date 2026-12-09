package vn.goalazo.model.fixtures;

public class RoundRobinMatchDraft {
    private final long seasonId;
    private final Long groupId;
    private final String stage;
    private final int roundNumber;
    private final int matchOrderInRound;
    private final long homeTeamId;
    private final String homeTeamName;
    private final long awayTeamId;
    private final String awayTeamName;

    public RoundRobinMatchDraft(
            long seasonId,
            Long groupId,
            String stage,
            int roundNumber,
            int matchOrderInRound,
            long homeTeamId,
            String homeTeamName,
            long awayTeamId,
            String awayTeamName) {
        this.seasonId = seasonId;
        this.groupId = groupId;
        this.stage = stage;
        this.roundNumber = roundNumber;
        this.matchOrderInRound = matchOrderInRound;
        this.homeTeamId = homeTeamId;
        this.homeTeamName = homeTeamName;
        this.awayTeamId = awayTeamId;
        this.awayTeamName = awayTeamName;
    }

    public long getSeasonId() {
        return seasonId;
    }

    public Long getGroupId() {
        return groupId;
    }

    public String getStage() {
        return stage;
    }

    public int getRoundNumber() {
        return roundNumber;
    }

    public int getMatchOrderInRound() {
        return matchOrderInRound;
    }

    public long getHomeTeamId() {
        return homeTeamId;
    }

    public String getHomeTeamName() {
        return homeTeamName;
    }

    public long getAwayTeamId() {
        return awayTeamId;
    }

    public String getAwayTeamName() {
        return awayTeamName;
    }
}