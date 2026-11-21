package com.manulife.electrical.model;

public record RequirementParseResult(
        RequirementSpec requirementSpec,
        RequirementParseMetadata metadata
) {}
