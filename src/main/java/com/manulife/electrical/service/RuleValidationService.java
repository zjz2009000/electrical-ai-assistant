package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.NetSpec;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.SymbolDefinition;
import com.manulife.electrical.model.ValidationIssue;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RuleValidationService {

    private static final Set<String> EXTERNAL_NODES = Set.of("SOURCE", "CONTROL_L", "CONTROL_N", "DI_SUPPLY", "DI_COMMON", "FIRE_SIGNAL", "FIRE_COMMON", "DCS_EARTH");
    private final SymbolLibraryService symbolLibraryService;
    private final TemplateLibraryService templateLibraryService;

    public RuleValidationService(SymbolLibraryService symbolLibraryService, TemplateLibraryService templateLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
        this.templateLibraryService = templateLibraryService;
    }

    public List<ValidationIssue> validate(DrawingSpec spec) {
        List<ValidationIssue> issues = new ArrayList<>();
        try {
            templateLibraryService.get(spec.templateId());
        } catch (IllegalArgumentException ex) {
            add(issues, "E000", Severity.BLOCKING, "templateId", ex.getMessage());
        }
        if (spec.ratedPowerKw() == null || spec.ratedPowerKw() <= 0) add(issues, "E001", Severity.BLOCKING, "ratedPowerKw", "电机额定功率必须大于0。");
        if (!Boolean.TRUE.equals(spec.localControl()) && !Boolean.TRUE.equals(spec.remoteControl())) add(issues, "E003", Severity.BLOCKING, "controlMode", "至少选择一种控制模式。");
        Map<String, DeviceSpec> devices = validateDevices(spec, issues);
        validateNets(spec, devices, issues);
        validateShieldGrounding(spec, issues);
        if (spec.startingMethod() == StartingMethod.DOL) validateDol(spec, issues);
        if (spec.startingMethod() == StartingMethod.VFD) validateVfd(spec, issues);
        if (spec.openQuestions().stream().anyMatch(question -> question.severity() == Severity.BLOCKING)) add(issues, "E007", Severity.BLOCKING, "openQuestions", "存在未确认的阻断问题，只能生成工程预览。");
        return List.copyOf(issues);
    }

    private Map<String, DeviceSpec> validateDevices(DrawingSpec spec, List<ValidationIssue> issues) {
        Map<String, DeviceSpec> devices = new LinkedHashMap<>();
        for (DeviceSpec device : spec.devices()) {
            if (devices.putIfAbsent(device.tag(), device) != null) add(issues, "E006", Severity.BLOCKING, "devices", "设备实例ID重复：" + device.tag());
            try {
                symbolLibraryService.get(device.symbolId());
            } catch (IllegalArgumentException ex) {
                add(issues, "E008", Severity.BLOCKING, "symbolId", ex.getMessage());
            }
        }
        return devices;
    }

    private void validateNets(DrawingSpec spec, Map<String, DeviceSpec> devices, List<ValidationIssue> issues) {
        Set<String> numbers = new HashSet<>();
        Set<String> connected = new HashSet<>();
        for (NetSpec net : spec.nets()) {
            if (!numbers.add(net.netNumber())) add(issues, "E201", Severity.BLOCKING, "nets", "网络编号重复：" + net.netNumber());
            if (net.terminals() == null || net.terminals().size() < 2) add(issues, "E202", Severity.BLOCKING, "nets", "网络至少需要两个端子：" + net.netNumber());
            if (net.terminals() == null) continue;
            for (String reference : net.terminals()) {
                connected.add(reference);
                validateTerminalReference(reference, devices, issues);
            }
        }
        for (DeviceSpec device : spec.devices()) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            for (String terminal : symbol.terminals()) {
                String reference = device.tag() + "." + terminal;
                if (isRequiredTerminal(device, terminal) && !connected.contains(reference)) add(issues, "E203", Severity.WARNING, "nets", "必需端子未连接：" + reference);
            }
        }
    }

    private void validateShieldGrounding(DrawingSpec spec, List<ValidationIssue> issues) {
        List<NetSpec> shieldNets = spec.nets().stream()
                .filter(net -> net.terminals() != null && net.terminals().stream().anyMatch(value -> value != null && value.endsWith(".SHIELD")))
                .toList();
        for (NetSpec net : shieldNets) {
            List<String> terminals = net.terminals() == null ? List.of() : net.terminals();
            long earthCount = terminals.stream().filter("DCS_EARTH"::equals).count();
            long shieldTerminalCount = terminals.stream().filter(value -> value.endsWith(".SHIELD")).count();
            if (shieldTerminalCount != 1) {
                add(issues, "E301", Severity.BLOCKING, "nets", "屏蔽网络必须且只能包含一个设备屏蔽端：" + net.netNumber());
            }
            if (earthCount == 0) {
                add(issues, "E302", Severity.BLOCKING, "nets", "屏蔽网络必须在DCS侧接地：" + net.netNumber());
            } else if (earthCount > 1) {
                add(issues, "E303", Severity.BLOCKING, "nets", "屏蔽网络禁止多点接地：" + net.netNumber());
            }
            boolean hasUnexpectedTerminal = terminals.stream()
                    .anyMatch(value -> !"DCS_EARTH".equals(value) && !value.endsWith(".SHIELD"));
            if (hasUnexpectedTerminal) {
                add(issues, "E304", Severity.BLOCKING, "nets", "屏蔽网络现场侧必须悬空，不得连接其他端子：" + net.netNumber());
            }
        }
    }
    private void validateTerminalReference(String reference, Map<String, DeviceSpec> devices, List<ValidationIssue> issues) {
        int separator = reference.indexOf('.');
        if (separator < 0) {
            if (!EXTERNAL_NODES.contains(reference)) add(issues, "E204", Severity.BLOCKING, "nets", "未知外部节点：" + reference);
            return;
        }
        String deviceId = reference.substring(0, separator);
        String terminal = reference.substring(separator + 1);
        if (EXTERNAL_NODES.contains(deviceId)) return;
        DeviceSpec device = devices.get(deviceId);
        if (device == null) {
            add(issues, "E205", Severity.BLOCKING, "nets", "连接引用不存在的设备：" + deviceId);
            return;
        }
        SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
        if (!symbol.terminals().contains(terminal)) add(issues, "E206", Severity.BLOCKING, "nets", "设备端子不存在：" + reference);
    }

    private boolean isRequiredTerminal(DeviceSpec device, String terminal) {
        if (device.type().startsWith("DCS")) return true;
        if ("VFD".equals(device.type())) return Set.of("IN", "OUT", "PE").contains(terminal);
        return Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "MOTOR", "CONTACTOR_COIL", "RELAY_COIL", "OVERLOAD_NC", "OVERLOAD_NO").contains(device.type());
    }

    private void validateDol(DrawingSpec spec, List<ValidationIssue> issues) {
        requireFunction(spec, issues, "CONTROL_PROTECTION", "E101", "DOL控制回路缺少控制熔断器。");
        requireFunction(spec, issues, "STOP", "E102", "DOL控制回路缺少停止按钮常闭触点。");
        requireFunction(spec, issues, "OVERLOAD_TRIP", "E103", "DOL控制回路缺少FR1 95-96常闭触点。");
        requireFunction(spec, issues, "SELF_HOLD", "E104", "DOL控制回路缺少KM1自保持触点。");
        requireFunction(spec, issues, "MOTOR_CONTACTOR_COIL", "E105", "DOL控制回路缺少KM1线圈。");
        if (Boolean.TRUE.equals(spec.emergencyStop())) requireFunction(spec, issues, "EMERGENCY_STOP", "E106", "需求包含急停，但控制回路缺少急停常闭触点。");
        if (Boolean.TRUE.equals(spec.remoteControl())) {
            requireFunction(spec, issues, "REMOTE_RELAY_COIL", "E107", "远程控制缺少KA1中间继电器线圈。");
            requireFunction(spec, issues, "REMOTE_START", "E108", "远程控制缺少KA1常开启动接点。");
        }
        if (Boolean.TRUE.equals(spec.faultFeedback())) requireFunction(spec, issues, "FAULT_FEEDBACK_CONTACT", "E109", "故障反馈缺少FR1 97-98常开触点。");
        if (Boolean.TRUE.equals(spec.remoteModeFeedback()) && Boolean.TRUE.equals(spec.localControl()) && Boolean.TRUE.equals(spec.remoteControl())) requireFunction(spec, issues, "REMOTE_MODE_CONTACT", "E110", "远方状态反馈缺少SA1独立辅助触点。");
    }

    private void validateVfd(DrawingSpec spec, List<ValidationIssue> issues) {
        requireFunction(spec, issues, "CONTROL_PROTECTION", "E121", "VFD控制回路缺少控制熔断器。");
        if (Boolean.TRUE.equals(spec.emergencyStop())) requireFunction(spec, issues, "EMERGENCY_STOP", "E122", "VFD需求包含急停，但缺少急停常闭触点。");
        if (Boolean.TRUE.equals(spec.remoteControl())) {
            requireFunction(spec, issues, "REMOTE_RUN_RELAY_COIL", "E123", "VFD远程控制缺少KA1中间继电器线圈。");
            requireFunction(spec, issues, "REMOTE_RUN_CONTACT", "E124", "VFD远程控制缺少KA1运行接点。");
        }
        if (Boolean.TRUE.equals(spec.fireInterlock())) requireFunction(spec, issues, "FIRE_STOP_CONTACT", "E125", "VFD消防联锁缺少KF1停止接点。");
        if (Boolean.TRUE.equals(spec.runFeedback())) requireFunction(spec, issues, "VFD_RUN_FEEDBACK", "E126", "VFD缺少运行反馈DI。");
        if (Boolean.TRUE.equals(spec.faultFeedback())) requireFunction(spec, issues, "VFD_FAULT_FEEDBACK", "E127", "VFD缺少故障反馈DI。");
    }

    private void requireFunction(DrawingSpec spec, List<ValidationIssue> issues, String function, String code, String message) {
        if (spec.devices().stream().noneMatch(device -> function.equals(device.function()))) add(issues, code, Severity.BLOCKING, "devices", message);
    }

    private void add(List<ValidationIssue> issues, String code, Severity severity, String field, String message) {
        issues.add(new ValidationIssue(code, severity, field, message));
    }
}
