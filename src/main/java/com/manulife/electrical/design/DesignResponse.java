package com.manulife.electrical.design;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DesignResponse(UUID id, UUID projectId, String title, String loadTag, DesignStatus status, Integer currentRevision, String currentRevisionLabel, Long version, OffsetDateTime createdAt, OffsetDateTime updatedAt, String createdBy, String updatedBy) {
    static DesignResponse from(DesignEntity e) { return new DesignResponse(e.getId(), e.getProjectId(), e.getTitle(), e.getLoadTag(), e.getStatus(), e.getCurrentRevision(), e.getCurrentRevision() < 0 ? null : "P" + e.getCurrentRevision(), e.getVersion(), e.getCreatedAt(), e.getUpdatedAt(), e.getCreatedBy(), e.getUpdatedBy()); }
}
