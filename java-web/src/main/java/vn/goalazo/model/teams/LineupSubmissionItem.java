package vn.goalazo.model.teams;

/**
 * Input item for submitting a single player into a match lineup (MOD-03-04).
 */
public final class LineupSubmissionItem {
    private final long playerId;
    private final String selectionType;
    private final boolean captain;

    public LineupSubmissionItem(long playerId, String selectionType, boolean captain) {
        this.playerId = playerId;
        this.selectionType = selectionType;
        this.captain = captain;
    }

    public long getPlayerId() { return playerId; }
    public String getSelectionType() { return selectionType; }
    public boolean isCaptain() { return captain; }
}
