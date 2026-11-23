package com.manulife.electrical.project;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProjectResponse(
        UUID id, String projectCode, String projectName, String location, Integer voltageStandardV,
        ProjectStatus status, Long version, OffsetDateTime createdAt, OffsetDateTime updatedAt,
        String createdBy, String updatedBy
) {
    static ProjectResponse from(ProjectEntity entity) {
        return new ProjectResponse(entity.getId(), entity.getProjectCode(), entity.getProjectName(), entity.getLocation(),
                entity.getVoltageStandardV(), entity.getStatus(), entity.getVersion(), entity.getCreatedAt(), entity.getUpdatedAt(),
                entity.getCreatedBy(), entity.getUpdatedBy());
    }
}
