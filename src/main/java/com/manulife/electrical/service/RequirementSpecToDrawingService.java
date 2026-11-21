package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.FrequencyReferenceType;
import com.manulife.electrical.model.RequirementSpec;
import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.VfdControlMode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RequirementSpecToDrawingService {

    private final RequirementParserService requirementParserService;
    private final RequirementSpecValidator validator;

    public RequirementSpecToDrawingService(RequirementParserService requirementParserService, RequirementSpecValidator validator) {
        this.requirementParserService = requirementParserService;
        this.validator = validator;
    }

    public DrawingSpec convert(RequirementSpec spec) {
        validator.requireValid(spec);
        return requirementParserService.parse(toCanonicalRequirement(spec));
    }

    String toCanonicalRequirement(RequirementSpec spec) {
        List<String> parts = new ArrayList<>();
        parts.add("设备编号 " + spec.loadTag());
        if (spec.voltageV() != null) parts.add(spec.voltageV() + "V");
        if (spec.ratedPowerKw() != null) parts.add(formatNumber(spec.ratedPowerKw()) + "kW");
        parts.add(description(spec));
        if (spec.startingMethod() == StartingMethod.VFD) parts.add("变频控制回路");
        else if (spec.startingMethod() == StartingMethod.DOL) parts.add("直接启动控制回路");
        if (Boolean.TRUE.equals(spec.localControl()) && Boolean.TRUE.equals(spec.remoteControl())) parts.add("现场和DCS远程控制");
        else if (Boolean.TRUE.equals(spec.localControl())) parts.add("仅就地控制");
        else if (Boolean.TRUE.equals(spec.remoteControl())) parts.add("仅DCS远程控制");
        if (Boolean.TRUE.equals(spec.emergencyStop())) parts.add("带急停");
        if (Boolean.TRUE.equals(spec.runFeedback())) parts.add("运行反馈");
        if (Boolean.TRUE.equals(spec.faultFeedback())) parts.add("故障反馈");
        if (Boolean.TRUE.equals(spec.remoteModeFeedback())) parts.add("远方状态");
        if (Boolean.TRUE.equals(spec.fireInterlock())) parts.add("消防联锁停机");
        if (Boolean.TRUE.equals(spec.bypassRequired())) parts.add("需要旁路"); else parts.add("不需要旁路");
        if (spec.controlVoltageV() != null) parts.add("控制电源" + spec.controlVoltageV() + "V");
        if (spec.vfdControlMode() == VfdControlMode.THREE_WIRE_PULSE) parts.add("采用三线脉冲控制");
        else if (spec.vfdControlMode() == VfdControlMode.TWO_WIRE_MAINTAINED) parts.add("采用两线保持控制");
        addFrequencyReference(parts, spec.frequencyReferenceType());
        return String.join("，", parts) + "。";
    }

    private String description(RequirementSpec spec) {
        return spec.description() == null || spec.description().isBlank() ? "三相异步电机" : spec.description();
    }

    private void addFrequencyReference(List<String> parts, FrequencyReferenceType type) {
        if (type == null || type == FrequencyReferenceType.UNCONFIRMED) return;
        switch (type) {
            case ANALOG_4_20_MA -> parts.add("频率给定采用4-20mA");
            case ANALOG_0_10_V -> parts.add("频率给定采用0-10V");
            case FIELDBUS -> parts.add("频率采用通讯给定");
            case LOCAL_KEYPAD -> parts.add("频率采用本地面板给定");
            default -> { }
        }
    }

    private String formatNumber(Double value) {
        return value % 1 == 0 ? String.valueOf(value.intValue()) : value.toString();
    }
}
