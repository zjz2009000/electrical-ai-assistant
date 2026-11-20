package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RuleValidationService {
    public List<ValidationIssue> validate(DrawingSpec spec) {
        List<ValidationIssue> issues = new ArrayList<>();
        if (spec.ratedPowerKw() == null || spec.ratedPowerKw() <= 0) add(issues, "E001", Severity.BLOCKING, "ratedPowerKw", "电机额定功率必须大于0。" );
        if (spec.voltageV() == null || spec.voltageV() <= 0) add(issues, "E002", Severity.BLOCKING, "voltageV", "主回路电压必须大于0。" );
        if (!Boolean.TRUE.equals(spec.localControl()) && !Boolean.TRUE.equals(spec.remoteControl())) add(issues, "E003", Severity.BLOCKING, "controlMode", "至少选择一种控制模式。" );
        if (spec.startingMethod() == StartingMethod.VFD && Boolean.TRUE.equals(spec.bypassRequired()) && spec.devices().stream().noneMatch(d -> "VFD_BYPASS".equals(d.function()))) add(issues, "E004", Severity.BLOCKING, "devices", "要求旁路时必须存在旁路接触器。" );
        if (spec.connections().stream().noneMatch(c -> "PE".equals(c.from()) && c.to().endsWith(".PE"))) add(issues, "E005", Severity.BLOCKING, "connections", "电机必须具有PE保护接地连接。" );
        Set<String> tags = new HashSet<>();
        for (DeviceSpec device : spec.devices()) if (!tags.add(device.tag())) add(issues, "E006", Severity.BLOCKING, "devices", "设备Tag重复：" + device.tag());
        if (spec.openQuestions().stream().anyMatch(q -> q.severity() == Severity.BLOCKING)) add(issues, "E007", Severity.BLOCKING, "openQuestions", "存在未确认的阻断问题，当前图纸仅可预览，不可签发。" );
        if (spec.ratedPowerKw() != null && spec.ratedPowerKw() > 200 && spec.voltageV() != null && spec.voltageV() <= 400) add(issues, "W001", Severity.WARNING, "voltageV", "大功率低压电机需要复核启动压降、母线容量及启动方式。" );
        return List.copyOf(issues);
    }

    private void add(List<ValidationIssue> issues, String code, Severity severity, String field, String message) {
        issues.add(new ValidationIssue(code, severity, field, message));
    }
}
