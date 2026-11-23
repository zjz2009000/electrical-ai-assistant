package com.manulife.electrical.design;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "design_revisions", uniqueConstraints = @UniqueConstraint(name = "uk_design_revision", columnNames = {"design_id", "revision_number"}), indexes = @Index(name = "idx_revision_design", columnList = "design_id"))
public class DesignRevisionEntity {
    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");
    @Id private UUID id;
    @Column(name = "design_id", nullable = false) private UUID designId;
    @Column(name = "revision_number", nullable = false) private Integer revisionNumber;
    @Column(name = "requirement_text", nullable = false, length = 16000) private String requirementText;
    @Column(name = "parser_mode", nullable = false, length = 20) private String parserMode;
    @Column(name = "parser_provider", nullable = false, length = 40) private String parserProvider;
    @Column(name = "parser_model", length = 200) private String parserModel;
    @Column(name = "fallback_used", nullable = false) private Boolean fallbackUsed;
    @Lob @Column(name = "requirement_spec_json", nullable = false) private String requirementSpecJson;
    @Lob @Column(name = "drawing_spec_json", nullable = false) private String drawingSpecJson;
    @Lob @Column(name = "validation_issues_json", nullable = false) private String validationIssuesJson;
    @Column(nullable = false) private Boolean renderable;
    @Column(name = "snapshot_sha256", nullable = false, length = 64) private String snapshotSha256;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "created_by", nullable = false, length = 100) private String createdBy;
    protected DesignRevisionEntity() {}
    public DesignRevisionEntity(UUID designId, Integer revisionNumber, String requirementText, String parserMode, String parserProvider, String parserModel, Boolean fallbackUsed, String requirementSpecJson, String drawingSpecJson, String validationIssuesJson, Boolean renderable, String snapshotSha256, String createdBy) {
        this.id = UUID.randomUUID(); this.designId = designId; this.revisionNumber = revisionNumber; this.requirementText = requirementText;
        this.parserMode = parserMode; this.parserProvider = parserProvider; this.parserModel = parserModel; this.fallbackUsed = fallbackUsed;
        this.requirementSpecJson = requirementSpecJson; this.drawingSpecJson = drawingSpecJson; this.validationIssuesJson = validationIssuesJson;
        this.renderable = renderable; this.snapshotSha256 = snapshotSha256; this.createdBy = createdBy;
    }
    @PrePersist void prePersist() { createdAt = OffsetDateTime.now(HONG_KONG); }
    public UUID getId() { return id; } public UUID getDesignId() { return designId; } public Integer getRevisionNumber() { return revisionNumber; }
    public String getRequirementText() { return requirementText; } public String getParserMode() { return parserMode; } public String getParserProvider() { return parserProvider; }
    public String getParserModel() { return parserModel; } public Boolean getFallbackUsed() { return fallbackUsed; } public String getRequirementSpecJson() { return requirementSpecJson; }
    public String getDrawingSpecJson() { return drawingSpecJson; } public String getValidationIssuesJson() { return validationIssuesJson; } public Boolean getRenderable() { return renderable; }
    public String getSnapshotSha256() { return snapshotSha256; } public OffsetDateTime getCreatedAt() { return createdAt; } public String getCreatedBy() { return createdBy; }
}
