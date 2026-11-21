package com.manulife.electrical.model;

import jakarta.validation.constraints.NotBlank;

public record ProviderDesignRequest(
        @NotBlank String requirement,
        RequirementParserMode parserMode
) {}
