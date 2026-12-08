package vn.goalazo.model.teams;

import java.time.LocalDateTime;

/**
 * Domain model mapped to dbo.[match_lineups].
 */
public final class MatchLineupEntry {
    public static final String SELECTION_STARTER = "starter";
    public static final String SELECTION_SUBSTITUTE = "substitute";

    public static final String STATUS_ON_FIELD = "on_field";
    public static final String STATUS_BENCH = "bench";
    public static final String STATUS_OFF_FIELD = "off_field";
    public static final String STATUS_SENT_OFF = "sent_off";

    private long lineupId;
    private long matchId;
    private long teamId;
    private long playerId;
    private String playerName;
    private String position;
    private Integer jerseyNumber;
    private String selectionType;
    private boolean captain;
    private String matchStatus;
    private Long approvedBy;
    private LocalDateTime approvedAt;

    public MatchLineupEntry() {}

    public MatchLineupEntry(long lineupId, long matchId, long teamId, long playerId,
                            String playerName, String position, Integer jerseyNumber,
                            String selectionType, boolean captain, String matchStatus,
                            Long approvedBy, LocalDateTime approvedAt) {
        this.lineupId = lineupId;
        this.matchId = matchId;
        this.teamId = teamId;
        this.playerId = playerId;
        this.playerName = playerName;
        this.position = position;
        this.jerseyNumber = jerseyNumber;
        this.selectionType = selectionType;
        this.captain = captain;
        this.matchStatus = matchStatus;
        this.approvedBy = approvedBy;
        this.approvedAt = approvedAt;
    }

    public long getLineupId() { return lineupId; }
    public void setLineupId(long lineupId) { this.lineupId = lineupId; }
    public long getMatchId() { return matchId; }
    public void setMatchId(long matchId) { this.matchId = matchId; }
    public long getTeamId() { return teamId; }
    public void setTeamId(long teamId) { this.teamId = teamId; }
    public long getPlayerId() { return playerId; }
    public void setPlayerId(long playerId) { this.playerId = playerId; }
    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public Integer getJerseyNumber() { return jerseyNumber; }
    public void setJerseyNumber(Integer jerseyNumber) { this.jerseyNumber = jerseyNumber; }
    public String getSelectionType() { return selectionType; }
    public void setSelectionType(String selectionType) { this.selectionType = selectionType; }
    public boolean isCaptain() { return captain; }
    public void setCaptain(boolean captain) { this.captain = captain; }
    public String getMatchStatus() { return matchStatus; }
    public void setMatchStatus(String matchStatus) { this.matchStatus = matchStatus; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
}
