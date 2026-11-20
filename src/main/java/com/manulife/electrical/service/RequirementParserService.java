package com.manulife.electrical.service;

import com.manulife.electrical.model.ConnectionSpec;
import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.OpenQuestion;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.model.StartingMethod;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class RequirementParserService {

    private static final Pattern POWER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:kW|KW|kw|千瓦)");
    private static final Pattern VOLTAGE_PATTERN = Pattern.compile("(\\d{2,4})\\s*(?:V|伏)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG_PATTERN = Pattern.compile("(?:设备编号|位号|tag)[:：\\s]*([A-Za-z0-9_-]+)", Pattern.CASE_INSENSITIVE);

    public DrawingSpec parse(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        Double power = findDouble(POWER_PATTERN, text);
        Integer voltage = findInteger(VOLTAGE_PATTERN, text, 380);
        String tag = findString(TAG_PATTERN, text, "M-001");
        StartingMethod method = lower.contains("变频") || lower.contains("vfd") ? StartingMethod.VFD : StartingMethod.DOL;
        Integer controlVoltage = lower.contains("dc24") || lower.contains("24v") ? 24 : 220;
        Boolean local = text.contains("就地") || text.contains("现场");
        Boolean remote = text.contains("远程") || text.contains("远方") || lower.contains("dcs") || lower.contains("plc");
        Boolean emergencyStop = text.contains("急停");
        Boolean runFeedback = text.contains("运行反馈") || text.contains("运行状态") || text.contains("运行");
        Boolean faultFeedback = text.contains("故障反馈") || text.contains("故障状态") || text.contains("故障");
        Boolean remoteModeFeedback = text.contains("远方状态") || text.contains("远程状态");
        Boolean fireInterlock = text.contains("消防") || text.contains("火灾联锁");
        Boolean bypassRequired = text.contains("旁路") && !text.contains("不要旁路");

        List<OpenQuestion> questions = new ArrayList<>();
        if (power == null) questions.add(new OpenQuestion("ratedPowerKw", "请确认电机额定功率，单位kW。", Severity.BLOCKING));
        if (!local && !remote) questions.add(new OpenQuestion("controlMode", "请确认就地、远程或就地/远程控制。", Severity.BLOCKING));
        questions.add(new OpenQuestion("shortCircuitCurrentKa", "请确认安装点预期短路电流，用于确定断路器分断能力。", Severity.BLOCKING));
        if (method == StartingMethod.VFD && fireInterlock) questions.add(new OpenQuestion("fireInterlockType", "请确认消防停机使用硬接点、普通DI或STO。", Severity.BLOCKING));

        String templateId = method == StartingMethod.VFD ? "MOTOR_VFD_LR" : "MOTOR_DOL_LR";
        return new DrawingSpec(
                templateId,
                "ENTERPRISE_ELECTRICAL_V1",
                "ELEC-" + tag + "-001",
                tag + " 电机控制原理图",
                "A3",
                "P0",
                tag,
                inferDescription(text),
                voltage,
                3,
                50,
                power,
                method,
                controlVoltage,
                local,
                remote,
                emergencyStop,
                runFeedback,
                faultFeedback,
                remoteModeFeedback,
                fireInterlock,
                bypassRequired,
                buildDevices(method, power, voltage, controlVoltage, remote, bypassRequired),
                buildConnections(method),
                List.copyOf(questions)
        );
    }

    private List<DeviceSpec> buildDevices(StartingMethod method, Double power, Integer voltage, Integer controlVoltage, Boolean remote, Boolean bypassRequired) {
        List<DeviceSpec> devices = new ArrayList<>();
        devices.add(device("QF1", "IEC_QF_3P", "MCCB", "SHORT_CIRCUIT_PROTECTION", Map.of("VOLTAGE", voltage.toString())));
        if (method == StartingMethod.DOL) {
            devices.add(device("KM1", "IEC_KM_COIL", "CONTACTOR", "MOTOR_SWITCHING", Map.of("COIL_VOLTAGE", controlVoltage.toString())));
            devices.add(device("FR1", "IEC_FR_3P", "OVERLOAD_RELAY", "OVERLOAD_PROTECTION", Map.of()));
        } else {
            devices.add(device("VFD1", "IEC_VFD", "VFD", "MOTOR_SPEED_CONTROL", Map.of("POWER", value(power))));
            if (Boolean.TRUE.equals(bypassRequired)) devices.add(device("KM-BP", "IEC_KM_COIL", "CONTACTOR", "VFD_BYPASS", Map.of()));
        }
        devices.add(device("M1", "IEC_MOTOR_3P", "MOTOR", "LOAD", Map.of("POWER", value(power), "VOLTAGE", voltage.toString())));
        devices.add(device("XT1", "IEC_TERMINAL", "TERMINAL_BLOCK", "FIELD_TERMINALS", Map.of()));
        if (Boolean.TRUE.equals(remote)) {
            devices.add(device("DO1", "DCS_DO", "DCS_DO", "REMOTE_START", Map.of("SIGNAL", "START")));
            devices.add(device("DI1", "DCS_DI", "DCS_DI", "RUN_FEEDBACK", Map.of("SIGNAL", "RUN")));
            devices.add(device("DI2", "DCS_DI", "DCS_DI", "FAULT_FEEDBACK", Map.of("SIGNAL", "FAULT")));
        }
        return List.copyOf(devices);
    }

    private List<ConnectionSpec> buildConnections(StartingMethod method) {
        List<ConnectionSpec> connections = new ArrayList<>();
        connections.add(new ConnectionSpec("L1/L2/L3", "QF1.IN", "P001"));
        if (method == StartingMethod.DOL) {
            connections.add(new ConnectionSpec("QF1.OUT", "KM1.IN", "P002"));
            connections.add(new ConnectionSpec("KM1.OUT", "FR1.IN", "P003"));
            connections.add(new ConnectionSpec("FR1.OUT", "XT1.IN", "P004"));
        } else {
            connections.add(new ConnectionSpec("QF1.OUT", "VFD1.IN", "P002"));
            connections.add(new ConnectionSpec("VFD1.OUT", "XT1.IN", "P003"));
        }
        connections.add(new ConnectionSpec("XT1.OUT", "M1.U/V/W", "P005"));
        connections.add(new ConnectionSpec("PE", "M1.PE", "PE"));
        return List.copyOf(connections);
    }

    private DeviceSpec device(String tag, String symbolId, String type, String function, Map<String, String> attributes) {
        return new DeviceSpec(tag, symbolId, type, function, attributes);
    }

    private Double findDouble(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Double.valueOf(matcher.group(1)) : null;
    }

    private Integer findInteger(Pattern pattern, String text, Integer defaultValue) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : defaultValue;
    }

    private String findString(Pattern pattern, String text, String defaultValue) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : defaultValue;
    }

    private String inferDescription(String text) {
        if (text.contains("水泵")) return "水泵电机";
        if (text.contains("风机")) return "风机电机";
        return "三相异步电机";
    }

    private String value(Double value) {
        return value == null ? "TBD" : value.toString();
    }
}
