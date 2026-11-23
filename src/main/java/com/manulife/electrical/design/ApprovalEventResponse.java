package com.manulife.electrical.design;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ApprovalEventResponse(UUID id, UUID designId, Integer revisionNumber, String revision, ApprovalAction action, DesignStatus fromStatus, DesignStatus toStatus, String actor, String comment, String snapshotSha256, OffsetDateTime createdAt) {
    static ApprovalEventResponse from(DesignApprovalEventEntity entity) {
        return new ApprovalEventResponse(entity.getId(), entity.getDesignId(), entity.getRevisionNumber(), "P" + entity.getRevisionNumber(), entity.getAction(), entity.getFromStatus(), entity.getToStatus(), entity.getActor(), entity.getComment(), entity.getSnapshotSha256(), entity.getCreatedAt());
    }
}
