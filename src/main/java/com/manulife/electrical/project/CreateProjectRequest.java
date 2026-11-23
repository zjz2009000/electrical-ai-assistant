package com.manulife.electrical.project;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank @Size(max = 64) String projectCode,
        @NotBlank @Size(max = 200) String projectName,
        @Size(max = 200) String location,
        @Min(1) @Max(1000) Integer voltageStandardV,
        @Size(max = 100) String actor
) {}
