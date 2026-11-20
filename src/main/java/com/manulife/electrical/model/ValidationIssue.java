package com.manulife.electrical.model;

public record ValidationIssue(String code, Severity severity, String field, String message) {}
