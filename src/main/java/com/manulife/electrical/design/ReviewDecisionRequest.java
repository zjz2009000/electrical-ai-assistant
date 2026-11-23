package com.manulife.electrical.design;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewDecisionRequest(@NotNull Integer revisionNumber, @NotNull Long designVersion, @NotBlank @Size(max = 100) String reviewer, @Size(max = 1000) String comment) {}
