package com.manulife.electrical.model;

import java.util.List;

public record DxfImportResult(String fileName, String dxfVersion, String encoding, Integer pairCount, List<DxfLayerDefinition> layers, List<DxfBlockDefinition> blocks, List<DxfInsertDefinition> inserts, List<String> textStyles, List<String> candidateTitleBlocks, List<String> warnings) {}
