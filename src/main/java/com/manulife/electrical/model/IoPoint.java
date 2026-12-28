package com.manulife.electrical.model;

public record IoPoint(
        String tag,
        String signalType,
        String description,
        String source,
        String destination
) {}
