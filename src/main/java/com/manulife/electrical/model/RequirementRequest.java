package com.manulife.electrical.model;

import jakarta.validation.constraints.NotBlank;

public record RequirementRequest(@NotBlank String requirement) {}
