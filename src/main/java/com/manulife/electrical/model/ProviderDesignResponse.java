package com.manulife.electrical.model;

import java.util.List;

public record ProviderDesignResponse(
        RequirementParseMetadata parserMetadata,
        RequirementSpec requirementSpec,
        DrawingSpec spec,
        List<ValidationIssue> validationIssues,
        Boolean renderable
) {}
