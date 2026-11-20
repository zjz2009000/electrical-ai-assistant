package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.ValidationIssue;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RuleValidationService {

    private final SymbolLibraryService symbolLibraryService;
    private final TemplateLibraryService templateLibraryService;

    public RuleValidationService(SymbolLibraryService symbolLibraryService, TemplateLibraryService templateLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
        this.templateLibraryService = templateLibraryService;
    }

    public List<ValidationIssue> validate(DrawingSpec spec) {
        List<ValidationIssue> issues = new ArrayList<>();
        validateTemplate(spec, issues);
        if (spec.ratedPowerKw() == null || spec.ratedPowerKw() <= 0) add(issues, "E001", Severity.BLOCKING, "ratedPowerKw", "电机额定功率必须大于0。");
        if (!Boolean.TRUE.equals(spec.localControl()) && !Boolean.TRUE.equals(spec.remoteControl())) add(issues, "E003", Severity.BLOCKING, "controlMode", "至少选择一种控制模式。");
        validateDevices(spec, issues);
        if (spec.connections().stream().noneMatch(connection -> "PE".equals(connection.from()) && connection.to().endsWith(".PE"))) add(issues, "E005", Severity.BLOCKING, "connections", "电机必须连接PE。");
        if (spec.startingMethod() == StartingMethod.DOL) validateDol(spec, issues);
        if (spec.openQuestions().stream().anyMatch(question -> question.severity() == Severity.BLOCKING)) add(issues, "E007", Severity.BLOCKING, "openQuestions", "存在未确认的阻断问题，只能生成工程预览。");
        return List.copyOf(issues);
    }

    private void validateTemplate(DrawingSpec spec, List<ValidationIssue> issues) {
        try { templateLibraryService.get(spec.templateId()); } catch (IllegalArgumentException ex) { add(issues, "E000", Severity.BLOCKING, "templateId", ex.getMessage()); }
    }

    private void validateDevices(DrawingSpec spec, List<ValidationIssue> issues) {
        Set<String> tags = new HashSet<>();
        for (DeviceSpec device : spec.devices()) {
            if (!tags.add(device.tag())) add(issues, "E006", Severity.BLOCKING, "devices", "设备Tag重复：" + device.tag());
            try { symbolLibraryService.get(device.symbolId()); } catch (IllegalArgumentException ex) { add(issues, "E008", Severity.BLOCKING, "symbolId", ex.getMessage()); }
        }
    }

    private void validateDol(DrawingSpec spec, List<ValidationIssue> issues) {
        requireFunction(spec, issues, "CONTROL_PROTECTION", "E101", "DOL控制回路缺少控制熔断器。");
        requireFunction(spec, issues, "STOP", "E102", "DOL控制回路缺少停止按钮常闭触点。");
        requireFunction(spec, issues, "OVERLOAD_TRIP", "E103", "DOL控制回路缺少热继电器95-96常闭触点。");
        requireFunction(spec, issues, "SELF_HOLD", "E104", "DOL控制回路缺少KM1自保持辅助触点。");
        requireFunction(spec, issues, "MOTOR_CONTACTOR_COIL", "E105", "DOL控制回路缺少KM1线圈。");
        if (Boolean.TRUE.equals(spec.emergencyStop())) requireFunction(spec, issues, "EMERGENCY_STOP", "E106", "需求包含急停，但控制回路缺少急停常闭触点。");
        if (Boolean.TRUE.equals(spec.remoteControl())) requireFunction(spec, issues, "REMOTE_START", "E107", "需求包含远程启动，但控制回路缺少DCS远程启动接点。");
    }

    private void requireFunction(DrawingSpec spec, List<ValidationIssue> issues, String function, String code, String message) {
        if (spec.devices().stream().noneMatch(device -> function.equals(device.function()))) add(issues, code, Severity.BLOCKING, "devices", message);
    }

    private void add(List<ValidationIssue> issues, String code, Severity severity, String field, String message) {
        issues.add(new ValidationIssue(code, severity, field, message));
    }
}
