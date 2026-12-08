package vn.goalazo.model.teams;

import java.time.LocalDate;

/**
 * Domain model mapped to dbo.[players].
 */
public final class Player {
    public static final String POS_GK = "GK";
    public static final String POS_DF = "DF";
    public static final String POS_MF = "MF";
    public static final String POS_FW = "FW";

    private long playerId;
    private long teamId;
    private String fullName;
    private LocalDate birthDate;
    private String position;
    private Integer jerseyNumber;
    private boolean eligible;
    private String photoUrl;

    public Player() {}

    public Player(long playerId, long teamId, String fullName, LocalDate birthDate,
                  String position, Integer jerseyNumber, boolean eligible, String photoUrl) {
        this.playerId = playerId;
        this.teamId = teamId;
        this.fullName = fullName;
        this.birthDate = birthDate;
        this.position = position;
        this.jerseyNumber = jerseyNumber;
        this.eligible = eligible;
        this.photoUrl = photoUrl;
    }

    public long getPlayerId() { return playerId; }
    public void setPlayerId(long playerId) { this.playerId = playerId; }
    public long getTeamId() { return teamId; }
    public void setTeamId(long teamId) { this.teamId = teamId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public Integer getJerseyNumber() { return jerseyNumber; }
    public void setJerseyNumber(Integer jerseyNumber) { this.jerseyNumber = jerseyNumber; }
    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
}
