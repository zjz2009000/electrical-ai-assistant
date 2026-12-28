package com.manulife.electrical.model;

import java.util.List;

public record CableSchedule(
        String drawingNumber,
        String revision,
        List<CableScheduleEntry> cables
) {}