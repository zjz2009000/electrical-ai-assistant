package com.manulife.electrical.model;

import jakarta.validation.constraints.NotBlank;

public record SymbolMappingRequest(@NotBlank String symbolId, @NotBlank String enterpriseBlockName, @NotBlank String sourceFile) {}
