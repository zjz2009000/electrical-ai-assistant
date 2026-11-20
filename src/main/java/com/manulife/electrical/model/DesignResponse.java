package com.manulife.electrical.model;

import java.util.List;

public record DesignResponse(DrawingSpec spec, List<ValidationIssue> validationIssues, boolean renderable) {}
