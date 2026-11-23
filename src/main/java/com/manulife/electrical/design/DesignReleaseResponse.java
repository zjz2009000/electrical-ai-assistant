package com.manulife.electrical.design;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DesignReleaseResponse(UUID id, UUID designId, Integer revisionNumber, String revision, ReleaseStatus status, String snapshotSha256, String approvedBy, OffsetDateTime approvedAt, OffsetDateTime supersededAt, Integer supersededByRevision) {
    static DesignReleaseResponse from(DesignReleaseEntity e) { return new DesignReleaseResponse(e.getId(), e.getDesignId(), e.getRevisionNumber(), "P" + e.getRevisionNumber(), e.getStatus(), e.getSnapshotSha256(), e.getApprovedBy(), e.getApprovedAt(), e.getSupersededAt(), e.getSupersededByRevision()); }
}
