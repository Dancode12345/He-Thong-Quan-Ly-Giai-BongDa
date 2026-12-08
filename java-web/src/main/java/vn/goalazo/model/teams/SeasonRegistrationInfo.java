package vn.goalazo.model.teams;

/**
 * Lightweight season metadata needed to enforce team registration and lineup rules.
 */
public final class SeasonRegistrationInfo {
    private final long seasonId;
    private final long competitionId;
    private final String name;
    private final int playersPerSide;
    private final String status;
    private final boolean registrationClosed;

    public SeasonRegistrationInfo(long seasonId, long competitionId, String name,
                                  int playersPerSide, String status, boolean registrationClosed) {
        this.seasonId = seasonId;
        this.competitionId = competitionId;
        this.name = name;
        this.playersPerSide = playersPerSide;
        this.status = status;
        this.registrationClosed = registrationClosed;
    }

    public long getSeasonId() { return seasonId; }
    public long getCompetitionId() { return competitionId; }
    public String getName() { return name; }
    public int getPlayersPerSide() { return playersPerSide; }
    public String getStatus() { return status; }
    public boolean isRegistrationClosed() { return registrationClosed; }
}
