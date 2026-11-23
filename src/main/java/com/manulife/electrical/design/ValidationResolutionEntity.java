package com.manulife.electrical.design;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "validation_resolutions", uniqueConstraints = @UniqueConstraint(name = "uk_resolution_revision_issue", columnNames = {"design_id", "revision_number", "issue_code"}))
public class ValidationResolutionEntity {
    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");
    @Id private UUID id;
    @Column(name = "design_id", nullable = false) private UUID designId;
    @Column(name = "revision_number", nullable = false) private Integer revisionNumber;
    @Column(name = "issue_code", nullable = false, length = 40) private String issueCode;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ResolutionStatus status;
    @Column(name = "confirmed_value", nullable = false, length = 500) private String confirmedValue;
    @Column(length = 40) private String unit;
    @Column(length = 1000) private String evidence;
    @Column(name = "resolved_by", nullable = false, length = 100) private String resolvedBy;
    @Column(name = "resolved_at", nullable = false) private OffsetDateTime resolvedAt;
    @Column(length = 1000) private String comment;
    protected ValidationResolutionEntity() {}
    public ValidationResolutionEntity(UUID designId, Integer revisionNumber, String issueCode, ResolutionStatus status, String confirmedValue, String unit, String evidence, String resolvedBy, String comment) {
        this.id=UUID.randomUUID(); this.designId=designId; this.revisionNumber=revisionNumber; this.issueCode=issueCode; this.status=status;
        this.confirmedValue=confirmedValue; this.unit=unit; this.evidence=evidence; this.resolvedBy=resolvedBy; this.comment=comment;
    }
    @PrePersist void prePersist(){resolvedAt=OffsetDateTime.now(HONG_KONG);}
    public UUID getId(){return id;} public UUID getDesignId(){return designId;} public Integer getRevisionNumber(){return revisionNumber;} public String getIssueCode(){return issueCode;}
    public ResolutionStatus getStatus(){return status;} public String getConfirmedValue(){return confirmedValue;} public String getUnit(){return unit;} public String getEvidence(){return evidence;}
    public String getResolvedBy(){return resolvedBy;} public OffsetDateTime getResolvedAt(){return resolvedAt;} public String getComment(){return comment;}
}
