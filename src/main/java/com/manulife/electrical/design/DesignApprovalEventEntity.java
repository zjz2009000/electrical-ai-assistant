package com.manulife.electrical.design;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "design_approval_events")
public class DesignApprovalEventEntity {
    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");
    @Id private UUID id;
    @Column(name = "design_id", nullable = false) private UUID designId;
    @Column(name = "revision_number", nullable = false) private Integer revisionNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ApprovalAction action;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", nullable = false, length = 30) private DesignStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 30) private DesignStatus toStatus;
    @Column(nullable = false, length = 100) private String actor;
    @Column(length = 1000) private String comment;
    @Column(name = "snapshot_sha256", nullable = false, length = 64) private String snapshotSha256;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    protected DesignApprovalEventEntity() {}
    public DesignApprovalEventEntity(UUID designId, Integer revisionNumber, ApprovalAction action, DesignStatus fromStatus, DesignStatus toStatus, String actor, String comment, String snapshotSha256) {
        this.id = UUID.randomUUID(); this.designId = designId; this.revisionNumber = revisionNumber; this.action = action;
        this.fromStatus = fromStatus; this.toStatus = toStatus; this.actor = actor; this.comment = comment; this.snapshotSha256 = snapshotSha256;
    }
    @PrePersist void prePersist() { createdAt = OffsetDateTime.now(HONG_KONG); }
    public UUID getId() { return id; } public UUID getDesignId() { return designId; } public Integer getRevisionNumber() { return revisionNumber; }
    public ApprovalAction getAction() { return action; } public DesignStatus getFromStatus() { return fromStatus; } public DesignStatus getToStatus() { return toStatus; }
    public String getActor() { return actor; } public String getComment() { return comment; } public String getSnapshotSha256() { return snapshotSha256; } public OffsetDateTime getCreatedAt() { return createdAt; }
}
