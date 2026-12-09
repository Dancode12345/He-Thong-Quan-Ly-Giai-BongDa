package vn.goalazo.model.fixtures;

public class KnockoutMatchDraft {
    private final int tempIndex;
    private final long seasonId;
    private final String stage;
    private final int roundNumber;
    private final int matchOrderInRound;
    private final Long homeTeamId;
    private final String homeTeamName;
    private final Long awayTeamId;
    private final String awayTeamName;
    private final Integer nextTempIndex;
    private final String nextSlot;

    public KnockoutMatchDraft(
            int tempIndex,
            long seasonId,
            String stage,
            int roundNumber,
            int matchOrderInRound,
            Long homeTeamId,
            String homeTeamName,
            Long awayTeamId,
            String awayTeamName,
            Integer nextTempIndex,
            String nextSlot) {
        this.tempIndex = tempIndex;
        this.seasonId = seasonId;
        this.stage = stage;
        this.roundNumber = roundNumber;
        this.matchOrderInRound = matchOrderInRound;
        this.homeTeamId = homeTeamId;
        this.homeTeamName = homeTeamName;
        this.awayTeamId = awayTeamId;
        this.awayTeamName = awayTeamName;
        this.nextTempIndex = nextTempIndex;
        this.nextSlot = nextSlot;
    }

    public int getTempIndex() {
        return tempIndex;
    }

    public long getSeasonId() {
        return seasonId;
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

    public Long getHomeTeamId() {
        return homeTeamId;
    }

    public String getHomeTeamName() {
        return homeTeamName;
    }

    public Long getAwayTeamId() {
        return awayTeamId;
    }

    public String getAwayTeamName() {
        return awayTeamName;
    }

    public Integer getNextTempIndex() {
        return nextTempIndex;
    }

    public String getNextSlot() {
        return nextSlot;
    }
}