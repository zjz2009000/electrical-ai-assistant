package com.manulife.electrical.model;

import java.util.List;

public record DrawingSpec(
        String documentType,
        String standardProfile,
        String drawingNumber,
        String title,
        String paperSize,
        String revision,
        String language,
        String loadTag,
        String description,
        Integer voltageV,
        Integer phases,
        Integer frequencyHz,
        Double ratedPowerKw,
        StartingMethod startingMethod,
        Integer controlVoltageV,
        Boolean localControl,
        Boolean remoteControl,
        Boolean emergencyStop,
        Boolean runFeedback,
        Boolean faultFeedback,
        Boolean remoteModeFeedback,
        Boolean fireInterlock,
        Boolean bypassRequired,
        List<DeviceSpec> devices,
        List<ConnectionSpec> connections,
        List<OpenQuestion> openQuestions
) {}
