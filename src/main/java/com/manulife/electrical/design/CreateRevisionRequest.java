package com.manulife.electrical.design;

import com.manulife.electrical.model.RequirementParserMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRevisionRequest(@NotBlank @Size(max = 16000) String requirement, RequirementParserMode parserMode, @Size(max = 100) String actor) {}
