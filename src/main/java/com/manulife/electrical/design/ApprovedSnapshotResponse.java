package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.JsonNode;

public record ApprovedSnapshotResponse(String fileName, Integer revisionNumber, String revision, String snapshotSha256, JsonNode drawingSpec) {}
