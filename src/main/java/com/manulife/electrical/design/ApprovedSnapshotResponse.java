package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;

public record ApprovedSnapshotResponse(
    String fileName,
    Integer revisionNumber,
    String revision,
    String snapshotSha256,
    String approvedBy,
    OffsetDateTime approvedAt,
    JsonNode drawingSpec
) {}