package com.manulife.electrical.model;

public record RequirementSpec(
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
        VfdControlMode vfdControlMode,
        FrequencyReferenceType frequencyReferenceType,
        Double shortCircuitCurrentKa,
        String dcsIoType,
        String fireInterlockType
) {}
