package com.manulife.electrical.model;

import java.util.List;

public record BlockAssetDiagnostics(
        String symbolId,
        String blockName,
        String sourceFile,
        Integer entityCount,
        Integer previewableEntityCount,
        List<String> entityTypes,
        List<String> unsupportedEntityTypes,
        List<String> attributeTags,
        List<String> layers,
        Double minX,
        Double minY,
        Double maxX,
        Double maxY,
        Boolean previewable
) {}
