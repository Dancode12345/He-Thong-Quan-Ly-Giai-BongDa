package vn.goalazo.model.teams;

/**
 * Domain model mapped to dbo.[teams].
 */
public final class Team {
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";

    private long teamId;
    private long seasonId;
    private Long groupId;
    private String groupCode;
    private Long coachUserId;
    private String name;
    private String shortName;
    private String city;
    private String logoUrl;
    private String homeColor;
    private String awayColor;
    private String coachName;
    private String managementJson;
    private String status;
    private String reviewNote;

    public Team() {}

    public Team(long teamId, long seasonId, Long groupId, String groupCode, Long coachUserId,
                String name, String shortName, String city, String logoUrl,
                String homeColor, String awayColor, String coachName, String managementJson,
                String status, String reviewNote) {
        this.teamId = teamId;
        this.seasonId = seasonId;
        this.groupId = groupId;
        this.groupCode = groupCode;
        this.coachUserId = coachUserId;
        this.name = name;
        this.shortName = shortName;
        this.city = city;
        this.logoUrl = logoUrl;
        this.homeColor = homeColor;
        this.awayColor = awayColor;
        this.coachName = coachName;
        this.managementJson = managementJson;
        this.status = status;
        this.reviewNote = reviewNote;
    }

    public long getTeamId() { return teamId; }
    public void setTeamId(long teamId) { this.teamId = teamId; }
    public long getSeasonId() { return seasonId; }
    public void setSeasonId(long seasonId) { this.seasonId = seasonId; }
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    public String getGroupCode() { return groupCode; }
    public void setGroupCode(String groupCode) { this.groupCode = groupCode; }
    public Long getCoachUserId() { return coachUserId; }
    public void setCoachUserId(Long coachUserId) { this.coachUserId = coachUserId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
    public String getHomeColor() { return homeColor; }
    public void setHomeColor(String homeColor) { this.homeColor = homeColor; }
    public String getAwayColor() { return awayColor; }
    public void setAwayColor(String awayColor) { this.awayColor = awayColor; }
    public String getCoachName() { return coachName; }
    public void setCoachName(String coachName) { this.coachName = coachName; }
    public String getManagementJson() { return managementJson; }
    public void setManagementJson(String managementJson) { this.managementJson = managementJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReviewNote() { return reviewNote; }
    public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
}
