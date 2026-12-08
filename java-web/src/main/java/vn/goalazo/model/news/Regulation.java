
package vn.goalazo.model.news;

import java.time.LocalDate;

public class Regulation {

    private long regulationId;
    private long seasonId;
    private String title;
    private String content;
    private String attachmentUrl;
    private int version = 1;
    private LocalDate effectiveAt;
    private String status = "draft";
    private Long updatedBy;

    public long getRegulationId() {
        return regulationId;
    }

    public void setRegulationId(long regulationId) {
        this.regulationId = regulationId;
    }

    public long getSeasonId() {
        return seasonId;
    }

    public void setSeasonId(long seasonId) {
        this.seasonId = seasonId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getAttachmentUrl() {
        return attachmentUrl;
    }

    public void setAttachmentUrl(String attachmentUrl) {
        this.attachmentUrl = attachmentUrl;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public LocalDate getEffectiveAt() {
        return effectiveAt;
    }

    public void setEffectiveAt(LocalDate effectiveAt) {
        this.effectiveAt = effectiveAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }
}
