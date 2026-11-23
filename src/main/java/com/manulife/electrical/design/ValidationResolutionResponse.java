package com.manulife.electrical.design;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ValidationResolutionResponse(UUID id, UUID designId, Integer revisionNumber, String revision, String issueCode, ResolutionStatus status, String confirmedValue, String unit, String evidence, String resolvedBy, OffsetDateTime resolvedAt, String comment) {
    static ValidationResolutionResponse from(ValidationResolutionEntity e){return new ValidationResolutionResponse(e.getId(),e.getDesignId(),e.getRevisionNumber(),"P"+e.getRevisionNumber(),e.getIssueCode(),e.getStatus(),e.getConfirmedValue(),e.getUnit(),e.getEvidence(),e.getResolvedBy(),e.getResolvedAt(),e.getComment());}
}
