package com.manulife.electrical.model;

import java.time.OffsetDateTime;
import java.util.List;

public record EnterpriseSymbolMapping(
        String symbolId,
        String enterpriseBlockName,
        String sourceFile,
        List<String> requiredAttributes,
        OffsetDateTime updatedAt
) {}
