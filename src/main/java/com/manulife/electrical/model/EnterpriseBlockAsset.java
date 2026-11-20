package com.manulife.electrical.model;

import java.time.OffsetDateTime;
import java.util.List;

public record EnterpriseBlockAsset(
        String symbolId,
        String blockName,
        String sourceFile,
        Double baseX,
        Double baseY,
        List<DxfEntityDefinition> entities,
        List<DxfAttributeDefinition> attributes,
        List<DxfLayerDefinition> layers,
        OffsetDateTime updatedAt
) {}
