package com.manulife.electrical.model;

public record CableScheduleEntry(
        String cableTag,
        String signalTag,
        String signalType,
        String service,
        String source,
        String destination,
        String cableSpecification,
        Boolean shielded,
        String shieldGrounding,
        String remarks
) {}