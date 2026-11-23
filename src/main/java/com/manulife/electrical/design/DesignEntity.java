package com.manulife.electrical.design;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "designs", indexes = @Index(name = "idx_design_project", columnList = "project_id"))
public class DesignEntity {
    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");
    @Id private UUID id;
    @Column(name = "project_id", nullable = false) private UUID projectId;
    @Column(nullable = false, length = 200) private String title;
    @Column(name = "load_tag", nullable = false, length = 64) private String loadTag;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private DesignStatus status;
    @Column(name = "current_revision", nullable = false) private Integer currentRevision;
    @Version @Column(nullable = false) private Long version;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;
    @Column(name = "created_by", nullable = false, length = 100) private String createdBy;
    @Column(name = "updated_by", nullable = false, length = 100) private String updatedBy;
    protected DesignEntity() {}
    public DesignEntity(UUID projectId, String title, String actor) {
        this.id = UUID.randomUUID(); this.projectId = projectId; this.title = title; this.loadTag = "PENDING";
        this.status = DesignStatus.DRAFT; this.currentRevision = -1; this.createdBy = actor; this.updatedBy = actor;
    }
    @PrePersist void prePersist() { OffsetDateTime now = OffsetDateTime.now(HONG_KONG); createdAt = now; updatedAt = now; }
    @PreUpdate void preUpdate() { updatedAt = OffsetDateTime.now(HONG_KONG); }
    public void applyRevision(Integer revision, String loadTag, Boolean blocked, String actor) {
        this.currentRevision = revision; this.loadTag = loadTag; this.status = Boolean.TRUE.equals(blocked) ? DesignStatus.BLOCKED : DesignStatus.READY_FOR_REVIEW; this.updatedBy = actor;
    }
    public void transitionTo(DesignStatus target, String actor) {
        this.status = target;
        this.updatedBy = actor;
    }
    public UUID getId() { return id; } public UUID getProjectId() { return projectId; } public String getTitle() { return title; }
    public String getLoadTag() { return loadTag; } public DesignStatus getStatus() { return status; } public Integer getCurrentRevision() { return currentRevision; }
    public Long getVersion() { return version; } public OffsetDateTime getCreatedAt() { return createdAt; } public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; } public String getUpdatedBy() { return updatedBy; }
}
