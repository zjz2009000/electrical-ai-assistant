package com.manulife.electrical.model;

import java.util.List;

public record RequirementParseMetadata(
        RequirementProviderType provider,
        String model,
        Boolean fallbackUsed,
        List<String> warnings
) {}
