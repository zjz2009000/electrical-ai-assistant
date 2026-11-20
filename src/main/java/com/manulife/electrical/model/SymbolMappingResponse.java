package com.manulife.electrical.model;

import java.util.List;

public record SymbolMappingResponse(String symbolId, String enterpriseBlockName, String sourceFile, List<String> requiredAttributes, Boolean compatible, List<String> issues) {}
