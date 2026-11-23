package com.manulife.electrical.design;

import com.manulife.electrical.model.RequirementParserMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDesignRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 16000) String requirement, RequirementParserMode parserMode, @Size(max = 100) String actor) {}
