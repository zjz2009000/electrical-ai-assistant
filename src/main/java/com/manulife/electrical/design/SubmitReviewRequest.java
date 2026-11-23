package com.manulife.electrical.design;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitReviewRequest(@NotNull Integer revisionNumber, @NotNull Long designVersion, @Size(max = 100) String actor, @Size(max = 1000) String comment) {}
