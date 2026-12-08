package vn.goalazo.model.teams;

import java.time.LocalDateTime;

/**
 * Domain model mapped to dbo.[player_documents].
 * Never expose privateFileKey on public views or commit personal files to Git.
 */
public final class PlayerDocument {
    public static final String TYPE_IDENTITY = "identity";
    public static final String TYPE_MEDICAL = "medical";
    public static final String TYPE_INSURANCE = "insurance";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";

    private long documentId;
    private long playerId;
    private String docType;
    private String privateFileKey;
    private String verifyStatus;
    private Long verifiedBy;
    private LocalDateTime verifiedAt;

    public PlayerDocument() {}

    public PlayerDocument(long documentId, long playerId, String docType, String privateFileKey,
                          String verifyStatus, Long verifiedBy, LocalDateTime verifiedAt) {
        this.documentId = documentId;
        this.playerId = playerId;
        this.docType = docType;
        this.privateFileKey = privateFileKey;
        this.verifyStatus = verifyStatus;
        this.verifiedBy = verifiedBy;
        this.verifiedAt = verifiedAt;
    }

    public long getDocumentId() { return documentId; }
    public void setDocumentId(long documentId) { this.documentId = documentId; }
    public long getPlayerId() { return playerId; }
    public void setPlayerId(long playerId) { this.playerId = playerId; }
    public String getDocType() { return docType; }
    public void setDocType(String docType) { this.docType = docType; }
    public String getPrivateFileKey() { return privateFileKey; }
    public void setPrivateFileKey(String privateFileKey) { this.privateFileKey = privateFileKey; }
    public String getVerifyStatus() { return verifyStatus; }
    public void setVerifyStatus(String verifyStatus) { this.verifyStatus = verifyStatus; }
    public Long getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(Long verifiedBy) { this.verifiedBy = verifiedBy; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
