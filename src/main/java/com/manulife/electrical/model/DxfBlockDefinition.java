package com.manulife.electrical.model;

import java.util.List;

public record DxfBlockDefinition(
        String name,
        Double baseX,
        Double baseY,
        Integer entityCount,
        List<String> entityTypes,
        List<String> layers,
        List<DxfAttributeDefinition> attributes,
        List<DxfEntityDefinition> entities
) {}
