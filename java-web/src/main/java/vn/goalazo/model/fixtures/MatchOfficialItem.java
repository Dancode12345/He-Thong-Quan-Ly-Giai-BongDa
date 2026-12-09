package vn.goalazo.model.fixtures;

public class MatchOfficialItem {
    private long matchOfficialId;
    private long matchId;
    private long userId;
    private String officialName;
    private String officialEmail;
    private String officialRole;
    private Long assignedBy;
    private String status;

    public long getMatchOfficialId() {
        return matchOfficialId;
    }

    public void setMatchOfficialId(long matchOfficialId) {
        this.matchOfficialId = matchOfficialId;
    }

    public long getMatchId() {
        return matchId;
    }

    public void setMatchId(long matchId) {
        this.matchId = matchId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getOfficialName() {
        return officialName;
    }

    public void setOfficialName(String officialName) {
        this.officialName = officialName;
    }

    public String getOfficialEmail() {
        return officialEmail;
    }

    public void setOfficialEmail(String officialEmail) {
        this.officialEmail = officialEmail;
    }

    public String getOfficialRole() {
        return officialRole;
    }

    public void setOfficialRole(String officialRole) {
        this.officialRole = officialRole;
    }

    public Long getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(Long assignedBy) {
        this.assignedBy = assignedBy;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}