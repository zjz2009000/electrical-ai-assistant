package com.manulife.electrical.design;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "design_releases", uniqueConstraints = @UniqueConstraint(name = "uk_design_release_revision", columnNames = {"design_id", "revision_number"}))
public class DesignReleaseEntity {
    private static final ZoneId HONG_KONG = ZoneId.of("Asia/Hong_Kong");
    @Id private UUID id;
    @Column(name = "design_id", nullable = false) private UUID designId;
    @Column(name = "revision_number", nullable = false) private Integer revisionNumber;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ReleaseStatus status;
    @Column(name = "snapshot_sha256", nullable = false, length = 64) private String snapshotSha256;
    @Column(name = "approved_by", nullable = false, length = 100) private String approvedBy;
    @Column(name = "approved_at", nullable = false) private OffsetDateTime approvedAt;
    @Column(name = "superseded_at") private OffsetDateTime supersededAt;
    @Column(name = "superseded_by_revision") private Integer supersededByRevision;
    protected DesignReleaseEntity() {}
    public DesignReleaseEntity(UUID designId, Integer revisionNumber, String snapshotSha256, String approvedBy) {
        this.id = UUID.randomUUID(); this.designId = designId; this.revisionNumber = revisionNumber; this.status = ReleaseStatus.APPROVED;
        this.snapshotSha256 = snapshotSha256; this.approvedBy = approvedBy;
    }
    @PrePersist void prePersist() { approvedAt = OffsetDateTime.now(HONG_KONG); }
    public void supersede(Integer revision) { status = ReleaseStatus.SUPERSEDED; supersededAt = OffsetDateTime.now(HONG_KONG); supersededByRevision = revision; }
    public UUID getId(){return id;} public UUID getDesignId(){return designId;} public Integer getRevisionNumber(){return revisionNumber;} public ReleaseStatus getStatus(){return status;}
    public String getSnapshotSha256(){return snapshotSha256;} public String getApprovedBy(){return approvedBy;} public OffsetDateTime getApprovedAt(){return approvedAt;}
    public OffsetDateTime getSupersededAt(){return supersededAt;} public Integer getSupersededByRevision(){return supersededByRevision;}
}
