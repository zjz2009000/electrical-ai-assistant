package com.manulife.electrical.design;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record IssueResolutionRequest(
        @NotBlank @Size(max=40) String issueCode,
        @NotNull ResolutionStatus status,
        @NotBlank @Size(max=500) String confirmedValue,
        @Size(max=40) String unit,
        @NotBlank @Size(max=1000) String evidence,
        @Size(max=1000) String comment
) {}
