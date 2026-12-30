package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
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
        Boolean emergencyStop = parseEmergencyStop(text);
        Boolean runFeedback = text.contains("运行反馈") || text.contains("运行状态") || text.contains("运行");
        Boolean faultFeedback = text.contains("故障反馈") || text.contains("故障状态") || text.contains("故障");
        Boolean remoteModeFeedback = text.contains("远方状态") || text.contains("远程状态");
        Boolean fireInterlock = parseFireInterlock(text);
        Boolean bypassRequired = parseBypassRequired(text);
        FrequencyReferenceType frequencyReference = frequencyReference(text, lower);
        VfdControlMode vfdControlMode = lower.contains("三线") || text.contains("启停脉冲") ? VfdControlMode.THREE_WIRE_PULSE : VfdControlMode.TWO_WIRE_MAINTAINED;
        List<DeviceSpec> devices = buildDevices(method, power, voltage, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback, fireInterlock, bypassRequired, frequencyReference, vfdControlMode);
        List<NetSpec> nets = method == StartingMethod.DOL
                ? buildDolNets(local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback)
                : buildVfdNets(local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback, fireInterlock, frequencyReference, vfdControlMode);
        return new DrawingSpec(method == StartingMethod.DOL ? "MOTOR_DOL_LR_V2" : "MOTOR_VFD_LR", "ENTERPRISE_ELECTRICAL_V1",
                "ELEC-" + tag + "-001", tag + " 电机控制原理图", "A3", "P0", tag, inferDescription(text), voltage, 3, 50,
                power, method, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback, fireInterlock,
                bypassRequired, devices, flattenNets(nets), nets, List.copyOf(openQuestions(power, local, remote, method, fireInterlock, frequencyReference, bypassRequired)));
    }

    private List<DeviceSpec> buildDevices(StartingMethod method, Double power, Integer voltage, Integer controlVoltage, Boolean local, Boolean remote,
            Boolean emergencyStop, Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback, Boolean fireInterlock,
            Boolean bypassRequired, FrequencyReferenceType frequencyReference, VfdControlMode vfdControlMode) {
        List<DeviceSpec> devices = new ArrayList<>();
        devices.add(device("QF1", "IEC_QF_3P", "MCCB", "SHORT_CIRCUIT_PROTECTION", Map.of("VOLTAGE", voltage.toString())));
        if (method == StartingMethod.VFD) {
            devices.add(device("VFD1", "IEC_VFD", "VFD", "MOTOR_SPEED_CONTROL", Map.of("POWER", value(power), "CONTROL_MODE", vfdControlMode.name(), "FREQUENCY_REFERENCE", frequencyReference.name())));
            if (Boolean.TRUE.equals(bypassRequired)) devices.add(device("KM_BP", "IEC_KM_COIL", "CONTACTOR_COIL", "VFD_BYPASS", Map.of("DEVICE_TAG", "KM-BP")));
        } else {
            devices.add(device("KM1_MAIN", "IEC_KM_MAIN_3P", "CONTACTOR_MAIN", "MOTOR_SWITCHING", Map.of("DEVICE_TAG", "KM1")));
            devices.add(device("FR1_MAIN", "IEC_FR_3P", "OVERLOAD_MAIN", "OVERLOAD_PROTECTION", Map.of("DEVICE_TAG", "FR1")));
        }
        devices.add(device("XT1", "IEC_TERMINAL", "TERMINAL_BLOCK", "FIELD_TERMINALS", Map.of()));
        devices.add(device("M1", "IEC_MOTOR_3P", "MOTOR", "LOAD", Map.of("POWER", value(power), "VOLTAGE", voltage.toString())));
        if (method == StartingMethod.DOL) addDolDevices(devices, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback);
        else addVfdDevices(devices, controlVoltage, local, remote, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback, fireInterlock, frequencyReference, vfdControlMode);
        return List.copyOf(devices);
    }

    private void addVfdDevices(List<DeviceSpec> devices, Integer controlVoltage, Boolean local, Boolean remote, Boolean emergencyStop,
            Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback, Boolean fireInterlock,
            FrequencyReferenceType frequencyReference, VfdControlMode vfdControlMode) {
        devices.add(device("FU1", "IEC_FUSE", "CONTROL_FUSE", "CONTROL_PROTECTION", Map.of()));
        if (Boolean.TRUE.equals(emergencyStop)) devices.add(device("ES1", "IEC_ESTOP_NC", "ESTOP_NC", "EMERGENCY_STOP", Map.of()));
        if (Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) devices.add(device("SA1_CTRL", "IEC_SELECTOR_LR", "SELECTOR", "LOCAL_REMOTE_SELECT", Map.of("DEVICE_TAG", "SA1")));
        if (Boolean.TRUE.equals(local)) {
            devices.add(device("SB1", "IEC_PB_NO", "PUSHBUTTON_NO", "LOCAL_RUN", Map.of()));
            if (vfdControlMode == VfdControlMode.THREE_WIRE_PULSE) devices.add(device("SB0", "IEC_PB_NC", "PUSHBUTTON_NC", "LOCAL_STOP", Map.of()));
        }
        if (Boolean.TRUE.equals(remote)) {
            devices.add(device("DO1", "DCS_DO", "DCS_DO", "REMOTE_RUN_COMMAND", Map.of("SIGNAL", "RUN", "OUTPUT_TYPE", "DRY_CONTACT")));
            devices.add(device("KA1_COIL", "IEC_RELAY_COIL", "RELAY_COIL", "REMOTE_RUN_RELAY_COIL", Map.of("DEVICE_TAG", "KA1", "COIL_VOLTAGE", controlVoltage.toString())));
            devices.add(device("KA1_NO", "IEC_RELAY_NO", "RELAY_AUX_NO", "REMOTE_RUN_CONTACT", Map.of("DEVICE_TAG", "KA1")));
            if (vfdControlMode == VfdControlMode.THREE_WIRE_PULSE) {
                devices.add(device("DO2", "DCS_DO", "DCS_DO", "REMOTE_STOP_COMMAND", Map.of("SIGNAL", "STOP", "OUTPUT_TYPE", "DRY_CONTACT")));
                devices.add(device("KA2_COIL", "IEC_RELAY_COIL", "RELAY_COIL", "REMOTE_STOP_RELAY_COIL", Map.of("DEVICE_TAG", "KA2", "COIL_VOLTAGE", controlVoltage.toString())));
                devices.add(device("KA2_NC", "IEC_RELAY_NC", "RELAY_AUX_NC", "REMOTE_STOP_CONTACT", Map.of("DEVICE_TAG", "KA2")));
            }
        }
        if (Boolean.TRUE.equals(fireInterlock)) {
            devices.add(device("KF1_COIL", "IEC_RELAY_COIL", "RELAY_COIL", "FIRE_INTERLOCK_RELAY", Map.of("DEVICE_TAG", "KF1", "COIL_VOLTAGE", controlVoltage.toString())));
            devices.add(device("KF1_NC", "IEC_RELAY_NC", "RELAY_AUX_NC", "FIRE_STOP_CONTACT", Map.of("DEVICE_TAG", "KF1")));
        }
        if (Boolean.TRUE.equals(runFeedback)) devices.add(device("DI1", "DCS_DI", "DCS_DI", "VFD_RUN_FEEDBACK", Map.of("SIGNAL", "RUN", "INPUT_TYPE", "DRY_CONTACT")));
        if (Boolean.TRUE.equals(faultFeedback)) devices.add(device("DI2", "DCS_DI", "DCS_DI", "VFD_FAULT_FEEDBACK", Map.of("SIGNAL", "FAULT", "INPUT_TYPE", "DRY_CONTACT")));
        if (Boolean.TRUE.equals(remoteModeFeedback) && Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) {
            devices.add(device("SA1_REMOTE", "IEC_SELECTOR_REMOTE_NO", "SELECTOR_AUX_NO", "REMOTE_MODE_CONTACT", Map.of("DEVICE_TAG", "SA1")));
            devices.add(device("DI3", "DCS_DI", "DCS_DI", "REMOTE_MODE_FEEDBACK", Map.of("SIGNAL", "REMOTE_MODE", "INPUT_TYPE", "DRY_CONTACT")));
        }
        if (frequencyReference == FrequencyReferenceType.ANALOG_4_20_MA || frequencyReference == FrequencyReferenceType.ANALOG_0_10_V) {
            devices.add(device("AO1", "DCS_AO", "DCS_AO", "SPEED_REFERENCE", Map.of("SIGNAL", "SPEED_REFERENCE", "RANGE", frequencyReference == FrequencyReferenceType.ANALOG_4_20_MA ? "4-20mA" : "0-10V")));
            devices.add(device("GA1", "IEC_ANALOG_ISOLATOR", "ANALOG_ISOLATOR", "SPEED_REFERENCE_ISOLATION", Map.of("SIGNAL", "SPEED_REFERENCE")));
        }
    }

    private List<NetSpec> buildVfdNets(Boolean local, Boolean remote, Boolean emergencyStop, Boolean runFeedback, Boolean faultFeedback,
            Boolean remoteModeFeedback, Boolean fireInterlock, FrequencyReferenceType frequencyReference, VfdControlMode vfdControlMode) {
        List<NetSpec> nets = new ArrayList<>();
        nets.add(net("P001", "POWER", "SOURCE.L1/L2/L3", "QF1.IN"));
        nets.add(net("P002", "POWER", "QF1.OUT", "VFD1.IN"));
        nets.add(net("P003", "POWER", "VFD1.OUT", "XT1.IN"));
        nets.add(net("P004", "POWER", "XT1.OUT", "M1.U/V/W"));
        nets.add(net("PE", "PE", "SOURCE.PE", "VFD1.PE", "XT1.PE", "M1.PE"));
        nets.add(net("C001", "CONTROL", "CONTROL_L", "FU1.1"));
        String controlStart = "FU1.2";
        if (Boolean.TRUE.equals(emergencyStop)) { nets.add(net("C002", "CONTROL", controlStart, "ES1.1")); controlStart = "ES1.2"; }
        if (Boolean.TRUE.equals(fireInterlock)) { nets.add(net("C003", "CONTROL", controlStart, "KF1_NC.21")); controlStart = "KF1_NC.22"; }
        if (Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) {
            nets.add(net("C010", "CONTROL", controlStart, "SA1_CTRL.C"));
            nets.add(net("C011", "CONTROL", "SA1_CTRL.L", "SB1.3"));
            nets.add(net("C012", "CONTROL", "SB1.4", "VFD1.DI_RUN"));
            nets.add(net("C013", "CONTROL", "SA1_CTRL.R", "KA1_NO.13"));
            nets.add(net("C014", "CONTROL", "KA1_NO.14", "VFD1.DI_RUN"));
        } else if (Boolean.TRUE.equals(local)) {
            nets.add(net("C010", "CONTROL", controlStart, "SB1.3")); nets.add(net("C011", "CONTROL", "SB1.4", "VFD1.DI_RUN"));
        } else if (Boolean.TRUE.equals(remote)) {
            nets.add(net("C010", "CONTROL", controlStart, "KA1_NO.13")); nets.add(net("C011", "CONTROL", "KA1_NO.14", "VFD1.DI_RUN"));
        }
        nets.add(net("C020", "CONTROL", "VFD1.DI_STOP", "CONTROL_N"));
        if (Boolean.TRUE.equals(fireInterlock)) { nets.add(net("F001", "FIRE", "FIRE_SIGNAL", "KF1_COIL.A1")); nets.add(net("F002", "FIRE", "KF1_COIL.A2", "FIRE_COMMON")); }
        if (Boolean.TRUE.equals(remote)) { nets.add(net("D001", "DCS", "DO1.OUT", "KA1_COIL.A1")); nets.add(net("D002", "DCS", "DO1.COM", "KA1_COIL.A2")); }
        if (vfdControlMode == VfdControlMode.THREE_WIRE_PULSE && Boolean.TRUE.equals(remote)) { nets.add(net("D003", "DCS", "DO2.OUT", "KA2_COIL.A1")); nets.add(net("D004", "DCS", "DO2.COM", "KA2_COIL.A2")); nets.add(net("C021", "CONTROL", "KA2_NC.21", "VFD1.DI_STOP")); }
        if (Boolean.TRUE.equals(runFeedback)) { nets.add(net("D010", "DCS", "DI_SUPPLY", "VFD1.RO_RUN_COM")); nets.add(net("D011", "DCS", "VFD1.RO_RUN_NO", "DI1.IN")); nets.add(net("D012", "DCS", "DI1.COM", "DI_COMMON")); }
        if (Boolean.TRUE.equals(faultFeedback)) { nets.add(net("D020", "DCS", "DI_SUPPLY", "VFD1.RO_FAULT_COM")); nets.add(net("D021", "DCS", "VFD1.RO_FAULT_NO", "DI2.IN")); nets.add(net("D022", "DCS", "DI2.COM", "DI_COMMON")); }
        if (Boolean.TRUE.equals(remoteModeFeedback) && Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) { nets.add(net("D030", "DCS", "DI_SUPPLY", "SA1_REMOTE.13")); nets.add(net("D031", "DCS", "SA1_REMOTE.14", "DI3.IN")); nets.add(net("D032", "DCS", "DI3.COM", "DI_COMMON")); }
        if (frequencyReference == FrequencyReferenceType.ANALOG_4_20_MA || frequencyReference == FrequencyReferenceType.ANALOG_0_10_V) { nets.add(net("A001", "DCS", "AO1.OUT+", "GA1.IN+")); nets.add(net("A002", "DCS", "AO1.OUT-", "GA1.IN-")); nets.add(net("A003", "DCS", "GA1.OUT+", "VFD1.AI1")); nets.add(net("A004", "DCS", "GA1.OUT-", "VFD1.ACOM")); nets.add(net("SH001", "SHIELD", "AO1.SHIELD", "DCS_EARTH")); }
        return List.copyOf(nets);
    }

    private Boolean parseBypassRequired(String text) {
        Boolean bypassNegated = text.contains("不要旁路")
                || text.contains("不需要旁路")
                || text.contains("无需旁路")
                || text.contains("无旁路")
                || text.contains("取消旁路")
                || text.contains("不设旁路")
                || text.contains("不设置旁路")
                || text.contains("不配置旁路")
                || text.contains("不带旁路");
        if (bypassNegated) return false;
        return text.contains("需要旁路")
                || text.contains("配置工频旁路")
                || text.contains("带旁路接触器")
                || text.contains("设置旁路")
                || text.contains("切换旁路");
    }
    // PHASE_071_RULE_NEGATION: explicit negation wins, same style as parseBypassRequired; otherwise the original keyword rule.
    private Boolean parseEmergencyStop(String text) {
        Boolean negated = text.contains("不需要急停") || text.contains("无需急停") || text.contains("不要急停") || text.contains("不设急停")
                || text.contains("不设置急停") || text.contains("不带急停") || text.contains("无急停") || text.contains("取消急停");
        if (negated) return false;
        return text.contains("急停");
    }
    private Boolean parseFireInterlock(String text) {
        Boolean negated = text.contains("不需要消防") || text.contains("无需消防") || text.contains("不要消防") || text.contains("不设消防")
                || text.contains("不设置消防") || text.contains("不带消防") || text.contains("无消防联锁") || text.contains("取消消防联锁");
        if (negated) return false;
        return text.contains("消防") || text.contains("火灾联锁");
    }
    private FrequencyReferenceType frequencyReference(String text, String lower) {
        if (text.contains("4-20") || text.contains("4～20") || text.contains("4~20")) return FrequencyReferenceType.ANALOG_4_20_MA;
        if (text.contains("0-10") || text.contains("0～10") || text.contains("0~10")) return FrequencyReferenceType.ANALOG_0_10_V;
        if (lower.contains("modbus") || lower.contains("profinet") || lower.contains("ethernet/ip") || text.contains("通讯给定")) return FrequencyReferenceType.FIELDBUS;
        if (text.contains("面板给定") || text.contains("本地给定")) return FrequencyReferenceType.LOCAL_KEYPAD;
        return FrequencyReferenceType.UNCONFIRMED;
    }

    private List<OpenQuestion> openQuestions(Double power, Boolean local, Boolean remote, StartingMethod method, Boolean fireInterlock, FrequencyReferenceType frequencyReference, Boolean bypassRequired) {
        List<OpenQuestion> questions = new ArrayList<>();
        if (power == null) questions.add(new OpenQuestion("ratedPowerKw", "请确认电机额定功率，单位kW。", Severity.BLOCKING));
        if (!local && !remote) questions.add(new OpenQuestion("controlMode", "请确认就地、远程或就地/远程控制。", Severity.BLOCKING));
        questions.add(new OpenQuestion("shortCircuitCurrentKa", "请确认安装点预期短路电流，用于最终确定断路器分断能力。", Severity.WARNING));
        if (Boolean.TRUE.equals(remote) && false) questions.add(new OpenQuestion("dcsIoType", "请确认DCS DI/DO是干接点还是24VDC湿接点。", Severity.BLOCKING));
        if (method == StartingMethod.VFD && fireInterlock) questions.add(new OpenQuestion("fireInterlockType", "请确认消防停机使用普通DI还是STO；STO安全功能需另行进行风险评估。", Severity.BLOCKING));
        if (method == StartingMethod.VFD && frequencyReference == FrequencyReferenceType.UNCONFIRMED) questions.add(new OpenQuestion("frequencyReferenceType", "请确认频率给定方式：4-20mA、0-10V、现场总线或本地面板。", Severity.BLOCKING));
        // PHASE_071_BYPASS_OPEN_QUESTION: KM_BP coil is listed but bypass power path / coil control is not generated yet; force manual design.
        if (Boolean.TRUE.equals(bypassRequired)) questions.add(new OpenQuestion("bypassRequired", "旁路回路（KM-BP主回路、切换逻辑与互锁）尚未自动生成，请人工设计并确认。", Severity.BLOCKING));
        return questions;
    }

    // DOL logic retained
    private void addDolDevices(List<DeviceSpec> devices, Integer controlVoltage, Boolean local, Boolean remote, Boolean emergencyStop, Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback) {
        devices.add(device("FU1", "IEC_FUSE", "CONTROL_FUSE", "CONTROL_PROTECTION", Map.of())); if (Boolean.TRUE.equals(emergencyStop)) devices.add(device("ES1", "IEC_ESTOP_NC", "ESTOP_NC", "EMERGENCY_STOP", Map.of()));
        devices.add(device("SB0", "IEC_PB_NC", "PUSHBUTTON_NC", "STOP", Map.of())); devices.add(device("FR1_NC", "IEC_FR_NC", "OVERLOAD_NC", "OVERLOAD_TRIP", Map.of("DEVICE_TAG", "FR1")));
        if (Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) devices.add(device("SA1_CTRL", "IEC_SELECTOR_LR", "SELECTOR", "LOCAL_REMOTE_SELECT", Map.of("DEVICE_TAG", "SA1")));
        if (Boolean.TRUE.equals(local)) devices.add(device("SB1", "IEC_PB_NO", "PUSHBUTTON_NO", "LOCAL_START", Map.of()));
        if (Boolean.TRUE.equals(remote)) { devices.add(device("DO1", "DCS_DO", "DCS_DO", "REMOTE_START_COMMAND", Map.of("SIGNAL", "START", "OUTPUT_TYPE", "DRY_CONTACT"))); devices.add(device("KA1_COIL", "IEC_RELAY_COIL", "RELAY_COIL", "REMOTE_RELAY_COIL", Map.of("DEVICE_TAG", "KA1", "COIL_VOLTAGE", controlVoltage.toString()))); devices.add(device("KA1_NO", "IEC_RELAY_NO", "RELAY_AUX_NO", "REMOTE_START", Map.of("DEVICE_TAG", "KA1"))); }
        devices.add(device("KM1_HOLD", "IEC_KM_NO", "CONTACTOR_AUX_NO", "SELF_HOLD", Map.of("DEVICE_TAG", "KM1"))); devices.add(device("KM1_COIL", "IEC_KM_COIL", "CONTACTOR_COIL", "MOTOR_CONTACTOR_COIL", Map.of("DEVICE_TAG", "KM1", "COIL_VOLTAGE", controlVoltage.toString())));
        if (Boolean.TRUE.equals(runFeedback)) { devices.add(device("KM1_RUN", "IEC_KM_NO", "CONTACTOR_AUX_NO", "RUN_FEEDBACK_CONTACT", Map.of("DEVICE_TAG", "KM1"))); devices.add(device("DI1", "DCS_DI", "DCS_DI", "RUN_FEEDBACK", Map.of("SIGNAL", "RUN", "INPUT_TYPE", "DRY_CONTACT"))); }
        if (Boolean.TRUE.equals(faultFeedback)) { devices.add(device("FR1_NO", "IEC_FR_NO", "OVERLOAD_NO", "FAULT_FEEDBACK_CONTACT", Map.of("DEVICE_TAG", "FR1"))); devices.add(device("DI2", "DCS_DI", "DCS_DI", "FAULT_FEEDBACK", Map.of("SIGNAL", "FAULT", "INPUT_TYPE", "DRY_CONTACT"))); }
        if (Boolean.TRUE.equals(remoteModeFeedback) && Boolean.TRUE.equals(local) && Boolean.TRUE.equals(remote)) { devices.add(device("SA1_REMOTE", "IEC_SELECTOR_REMOTE_NO", "SELECTOR_AUX_NO", "REMOTE_MODE_CONTACT", Map.of("DEVICE_TAG", "SA1"))); devices.add(device("DI3", "DCS_DI", "DCS_DI", "REMOTE_MODE_FEEDBACK", Map.of("SIGNAL", "REMOTE_MODE", "INPUT_TYPE", "DRY_CONTACT"))); }
    }

    private List<NetSpec> buildDolNets(Boolean local, Boolean remote, Boolean emergencyStop, Boolean runFeedback, Boolean faultFeedback, Boolean remoteModeFeedback) {
        List<NetSpec> nets=new ArrayList<>(); nets.add(net("P001","POWER","SOURCE.L1/L2/L3","QF1.IN"));nets.add(net("P002","POWER","QF1.OUT","KM1_MAIN.IN"));nets.add(net("P003","POWER","KM1_MAIN.OUT","FR1_MAIN.IN"));nets.add(net("P004","POWER","FR1_MAIN.OUT","XT1.IN"));nets.add(net("P005","POWER","XT1.OUT","M1.U/V/W"));nets.add(net("PE","PE","SOURCE.PE","XT1.PE","M1.PE"));nets.add(net("C001","CONTROL","CONTROL_L","FU1.1"));String start="FU1.2";if(Boolean.TRUE.equals(emergencyStop)){nets.add(net("C002","CONTROL",start,"ES1.1"));start="ES1.2";}nets.add(net("C003","CONTROL",start,"SB0.1"));nets.add(net("C004","CONTROL","SB0.2","FR1_NC.95"));String enable="FR1_NC.96";if(Boolean.TRUE.equals(local)&&Boolean.TRUE.equals(remote)){nets.add(net("C005","CONTROL",enable,"SA1_CTRL.C"));nets.add(net("C006","CONTROL","SA1_CTRL.L","SB1.3","KM1_HOLD.13"));nets.add(net("C007","CONTROL","SB1.4","KM1_HOLD.14","KM1_COIL.A1"));nets.add(net("C008","CONTROL","SA1_CTRL.R","KA1_NO.13"));nets.add(net("C009","CONTROL","KA1_NO.14","KM1_COIL.A1"));}else if(Boolean.TRUE.equals(local)){nets.add(net("C005","CONTROL",enable,"SB1.3","KM1_HOLD.13"));nets.add(net("C006","CONTROL","SB1.4","KM1_HOLD.14","KM1_COIL.A1"));}else if(Boolean.TRUE.equals(remote)){nets.add(net("C005","CONTROL",enable,"KA1_NO.13","KM1_HOLD.13"));nets.add(net("C006","CONTROL","KA1_NO.14","KM1_HOLD.14","KM1_COIL.A1"));}nets.add(net("C010","CONTROL","KM1_COIL.A2","CONTROL_N"));if(Boolean.TRUE.equals(remote)){nets.add(net("D001","DCS","DO1.OUT","KA1_COIL.A1"));nets.add(net("D002","DCS","DO1.COM","KA1_COIL.A2"));}if(Boolean.TRUE.equals(runFeedback)){nets.add(net("D010","DCS","DI_SUPPLY","KM1_RUN.13"));nets.add(net("D011","DCS","KM1_RUN.14","DI1.IN"));nets.add(net("D012","DCS","DI1.COM","DI_COMMON"));}if(Boolean.TRUE.equals(faultFeedback)){nets.add(net("D020","DCS","DI_SUPPLY","FR1_NO.97"));nets.add(net("D021","DCS","FR1_NO.98","DI2.IN"));nets.add(net("D022","DCS","DI2.COM","DI_COMMON"));}if(Boolean.TRUE.equals(remoteModeFeedback)&&Boolean.TRUE.equals(local)&&Boolean.TRUE.equals(remote)){nets.add(net("D030","DCS","DI_SUPPLY","SA1_REMOTE.13"));nets.add(net("D031","DCS","SA1_REMOTE.14","DI3.IN"));nets.add(net("D032","DCS","DI3.COM","DI_COMMON"));}return List.copyOf(nets);
    }

    private List<ConnectionSpec> flattenNets(List<NetSpec> nets){List<ConnectionSpec> connections=new ArrayList<>();for(NetSpec net:nets){if(net.terminals().size()<2)continue;String root=net.terminals().get(0);for(int i=1;i<net.terminals().size();i++)connections.add(new ConnectionSpec(root,net.terminals().get(i),net.netNumber()));}return List.copyOf(connections);}
    private NetSpec net(String number,String type,String... terminals){return new NetSpec(number,type,List.of(terminals));}
    private DeviceSpec device(String tag,String symbolId,String type,String function,Map<String,String> attributes){return new DeviceSpec(tag,symbolId,type,function,attributes);}
    private Double findDouble(Pattern pattern,String text){Matcher matcher=pattern.matcher(text);return matcher.find()?Double.valueOf(matcher.group(1)):null;}
    private Integer findInteger(Pattern pattern,String text,Integer defaultValue){Matcher matcher=pattern.matcher(text);return matcher.find()?Integer.valueOf(matcher.group(1)):defaultValue;}
    private String findString(Pattern pattern,String text,String defaultValue){Matcher matcher=pattern.matcher(text);return matcher.find()?matcher.group(1):defaultValue;}
    private String inferDescription(String text){if(text.contains("水泵"))return"水泵电机";if(text.contains("风机"))return"风机电机";return"三相异步电机";}
    private String value(Double value){return value==null?"TBD":value.toString();}
}
