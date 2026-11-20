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
        List<OpenQuestion> questions = openQuestions(power, local, remote, method, fireInterlock);
        String templateId = method == StartingMethod.DOL ? "MOTOR_DOL_LR_V2" : "MOTOR_VFD_LR";
        return new DrawingSpec(templateId, "ENTERPRISE_ELECTRICAL_V1", "ELEC-" + tag + "-001", tag + " 电机控制原理图", "A3", "P0", tag,
                inferDescription(text), voltage, 3, 50, power, method, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback,
                remoteModeFeedback, fireInterlock, bypassRequired, buildDevices(method, power, voltage, controlVoltage, local, remote, emergencyStop,
                runFeedback, faultFeedback, remoteModeFeedback, bypassRequired), buildConnections(method, remote, emergencyStop, runFeedback,
                faultFeedback, remoteModeFeedback), List.copyOf(questions));
    }

    private List<OpenQuestion> openQuestions(Double power, Boolean local, Boolean remote, StartingMethod method, Boolean fireInterlock) {
        List<OpenQuestion> questions = new ArrayList<>();
        if (power == null) questions.add(new OpenQuestion("ratedPowerKw", "请确认电机额定功率，单位kW。", Severity.BLOCKING));
        if (!local && !remote) questions.add(new OpenQuestion("controlMode", "请确认就地、远程或就地/远程控制。", Severity.BLOCKING));
        questions.add(new OpenQuestion("shortCircuitCurrentKa", "请确认安装点预期短路电流，用于确定断路器分断能力。", Severity.BLOCKING));
        if (method == StartingMethod.VFD && fireInterlock) questions.add(new OpenQuestion("fireInterlockType", "请确认消防停机使用硬接点、普通DI或STO。", Severity.BLOCKING));
        return questions;
    }

    private List<DeviceSpec> buildDevices(StartingMethod method, Double power, Integer voltage, Integer controlVoltage, Boolean local, Boolean remote,
                                          Boolean emergencyStop, Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback, Boolean bypassRequired) {
        List<DeviceSpec> devices = new ArrayList<>();
        devices.add(device("QF1", "IEC_QF_3P", "MCCB", "SHORT_CIRCUIT_PROTECTION", Map.of("VOLTAGE", voltage.toString())));
        if (method == StartingMethod.VFD) {
            devices.add(device("VFD1", "IEC_VFD", "VFD", "MOTOR_SPEED_CONTROL", Map.of("POWER", value(power))));
            if (Boolean.TRUE.equals(bypassRequired)) devices.add(device("KM-BP", "IEC_KM_COIL", "CONTACTOR_COIL", "VFD_BYPASS", Map.of()));
        } else {
            devices.add(device("KM1-M", "IEC_KM_MAIN_3P", "CONTACTOR_MAIN", "MOTOR_SWITCHING", Map.of("PARENT", "KM1")));
            devices.add(device("FR1-M", "IEC_FR_3P", "OVERLOAD_MAIN", "OVERLOAD_PROTECTION", Map.of("PARENT", "FR1")));
        }
        devices.add(device("XT1", "IEC_TERMINAL", "TERMINAL_BLOCK", "FIELD_TERMINALS", Map.of()));
        devices.add(device("M1", "IEC_MOTOR_3P", "MOTOR", "LOAD", Map.of("POWER", value(power), "VOLTAGE", voltage.toString())));
        if (method == StartingMethod.DOL) addDolControlDevices(devices, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback);
        return List.copyOf(devices);
    }

    private void addDolControlDevices(List<DeviceSpec> devices, Integer controlVoltage, Boolean local, Boolean remote, Boolean emergencyStop,
                                      Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback) {
        devices.add(device("FU1", "IEC_FUSE", "CONTROL_FUSE", "CONTROL_PROTECTION", Map.of()));
        if (Boolean.TRUE.equals(emergencyStop)) devices.add(device("ES1", "IEC_ESTOP_NC", "ESTOP_NC", "EMERGENCY_STOP", Map.of()));
        devices.add(device("SB0", "IEC_PB_NC", "PUSHBUTTON_NC", "STOP", Map.of()));
        devices.add(device("FR1-95/96", "IEC_FR_NC", "OVERLOAD_NC", "OVERLOAD_TRIP", Map.of("PARENT", "FR1")));
        if (Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) devices.add(device("SA1", "IEC_SELECTOR_LR", "SELECTOR", "LOCAL_REMOTE_SELECT", Map.of("POSITIONS", "LOCAL,REMOTE")));
        if (Boolean.TRUE.equals(local)) devices.add(device("SB1", "IEC_PB_NO", "PUSHBUTTON_NO", "LOCAL_START", Map.of()));
        if (Boolean.TRUE.equals(remote)) devices.add(device("KDO1", "IEC_REMOTE_NO", "REMOTE_CONTACT_NO", "REMOTE_START", Map.of("SOURCE", "DCS_DO1")));
        devices.add(device("KM1-H", "IEC_KM_NO", "CONTACTOR_AUX_NO", "SELF_HOLD", Map.of("PARENT", "KM1")));
        devices.add(device("KM1", "IEC_KM_COIL", "CONTACTOR_COIL", "MOTOR_CONTACTOR_COIL", Map.of("COIL_VOLTAGE", controlVoltage.toString())));
        if (Boolean.TRUE.equals(remote)) devices.add(device("DO1", "DCS_DO", "DCS_DO", "REMOTE_START_COMMAND", Map.of("SIGNAL", "START")));
        if (Boolean.TRUE.equals(runFeedback)) devices.add(device("KM1-RUN", "IEC_KM_NO", "CONTACTOR_AUX_NO", "RUN_FEEDBACK_CONTACT", Map.of("PARENT", "KM1")));
        if (Boolean.TRUE.equals(runFeedback)) devices.add(device("DI1", "DCS_DI", "DCS_DI", "RUN_FEEDBACK", Map.of("SIGNAL", "RUN")));
        if (Boolean.TRUE.equals(faultFeedback)) devices.add(device("DI2", "DCS_DI", "DCS_DI", "FAULT_FEEDBACK", Map.of("SIGNAL", "FAULT")));
        if (Boolean.TRUE.equals(remoteModeFeedback)) devices.add(device("DI3", "DCS_DI", "DCS_DI", "REMOTE_MODE_FEEDBACK", Map.of("SIGNAL", "REMOTE_MODE")));
    }

    private List<ConnectionSpec> buildConnections(StartingMethod method, Boolean remote, Boolean emergencyStop, Boolean runFeedback,
                                                   Boolean faultFeedback, Boolean remoteModeFeedback) {
        List<ConnectionSpec> connections = new ArrayList<>();
        connections.add(new ConnectionSpec("L1/L2/L3", "QF1.IN", "P001"));
        if (method == StartingMethod.VFD) {
            connections.add(new ConnectionSpec("QF1.OUT", "VFD1.IN", "P002"));
            connections.add(new ConnectionSpec("VFD1.OUT", "XT1.IN", "P003"));
        } else {
            connections.add(new ConnectionSpec("QF1.OUT", "KM1-M.IN", "P002"));
            connections.add(new ConnectionSpec("KM1-M.OUT", "FR1-M.IN", "P003"));
            connections.add(new ConnectionSpec("FR1-M.OUT", "XT1.IN", "P004"));
            String previous = "FU1.2";
            connections.add(new ConnectionSpec("CONTROL_L", "FU1.1", "C001"));
            if (Boolean.TRUE.equals(emergencyStop)) { connections.add(new ConnectionSpec(previous, "ES1.1", "C002")); previous = "ES1.2"; }
            connections.add(new ConnectionSpec(previous, "SB0.1", "C003"));
            connections.add(new ConnectionSpec("SB0.2", "FR1-95/96.95", "C004"));
            connections.add(new ConnectionSpec("FR1-95/96.96", "SA1.C", "C005"));
            connections.add(new ConnectionSpec("SA1.L", "SB1.3", "C006"));
            connections.add(new ConnectionSpec("SB1.4", "KM1.A1", "C007"));
            if (Boolean.TRUE.equals(remote)) {
                connections.add(new ConnectionSpec("SA1.R", "KDO1.1", "C008"));
                connections.add(new ConnectionSpec("KDO1.2", "KM1.A1", "C009"));
                connections.add(new ConnectionSpec("DO1.OUT", "KDO1.COIL", "D001"));
            }
            connections.add(new ConnectionSpec("KM1-H.13", "SB1.3", "C010"));
            connections.add(new ConnectionSpec("KM1-H.14", "KM1.A1", "C011"));
            connections.add(new ConnectionSpec("KM1.A2", "CONTROL_N", "C012"));
            if (Boolean.TRUE.equals(runFeedback)) connections.add(new ConnectionSpec("KM1-RUN.14", "DI1.IN", "D002"));
            if (Boolean.TRUE.equals(faultFeedback)) connections.add(new ConnectionSpec("FR1.TRIP", "DI2.IN", "D003"));
            if (Boolean.TRUE.equals(remoteModeFeedback)) connections.add(new ConnectionSpec("SA1.REMOTE_AUX", "DI3.IN", "D004"));
        }
        connections.add(new ConnectionSpec("XT1.OUT", "M1.U/V/W", "P005"));
        connections.add(new ConnectionSpec("PE", "M1.PE", "PE"));
        return List.copyOf(connections);
    }

    private DeviceSpec device(String tag, String symbolId, String type, String function, Map<String, String> attributes) {
        return new DeviceSpec(tag, symbolId, type, function, attributes);
    }

    private Double findDouble(Pattern pattern, String text) { Matcher matcher = pattern.matcher(text); return matcher.find() ? Double.valueOf(matcher.group(1)) : null; }
    private Integer findInteger(Pattern pattern, String text, Integer defaultValue) { Matcher matcher = pattern.matcher(text); return matcher.find() ? Integer.valueOf(matcher.group(1)) : defaultValue; }
    private String findString(Pattern pattern, String text, String defaultValue) { Matcher matcher = pattern.matcher(text); return matcher.find() ? matcher.group(1) : defaultValue; }
    private String inferDescription(String text) { if (text.contains("水泵")) return "水泵电机"; if (text.contains("风机")) return "风机电机"; return "三相异步电机"; }
    private String value(Double value) { return value == null ? "TBD" : value.toString(); }
}
