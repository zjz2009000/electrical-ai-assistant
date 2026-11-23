package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.OffsetDateTime;
import java.util.UUID;

public record RevisionResponse(UUID id, UUID designId, Integer revisionNumber, String revision, String requirementText, String parserMode, String parserProvider, String parserModel, Boolean fallbackUsed, JsonNode requirementSpec, JsonNode drawingSpec, JsonNode validationIssues, Boolean renderable, String snapshotSha256, OffsetDateTime createdAt, String createdBy) {}
