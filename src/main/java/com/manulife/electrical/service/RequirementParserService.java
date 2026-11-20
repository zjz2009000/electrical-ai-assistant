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

    public DrawingSpec parse(String requirement) {
        String text = requirement.trim();
        String lower = text.toLowerCase(Locale.ROOT);
        Double power = findDouble(POWER_PATTERN, text);
        Integer voltage = findInteger(VOLTAGE_PATTERN, text, 380);
        String loadTag = findString(TAG_PATTERN, text, "M-001");
        StartingMethod method = lower.contains("变频") || lower.contains("vfd") ? StartingMethod.VFD : StartingMethod.DOL;
        Integer controlVoltage = lower.contains("dc24") || lower.contains("24v") ? 24 : 220;
        boolean local = text.contains("就地") || text.contains("现场");
        boolean remote = text.contains("远程") || text.contains("远方") || lower.contains("dcs") || lower.contains("plc");
        boolean emergency = text.contains("急停");
        boolean runFeedback = text.contains("运行反馈") || text.contains("运行状态") || text.contains("运行");
        boolean faultFeedback = text.contains("故障反馈") || text.contains("故障状态") || text.contains("故障");
        boolean remoteFeedback = text.contains("远方状态") || text.contains("远程状态");
        boolean fireInterlock = text.contains("消防") || text.contains("火灾联锁");
        boolean bypass = text.contains("旁路");

        List<OpenQuestion> questions = new ArrayList<>();
        if (power == null) questions.add(new OpenQuestion("ratedPowerKw", "请确认电机额定功率，单位kW。", Severity.BLOCKING));
        if (!local && !remote) questions.add(new OpenQuestion("controlMode", "请确认控制方式：就地、远程或就地/远程。", Severity.BLOCKING));
        questions.add(new OpenQuestion("shortCircuitCurrentKa", "请确认安装点预期短路电流，用于确定保护器件分断能力。", Severity.BLOCKING));
        questions.add(new OpenQuestion("earthingSystem", "请确认接地系统，例如TN-S。", Severity.WARNING));
        if (method == StartingMethod.VFD && fireInterlock) questions.add(new OpenQuestion("fireInterlockType", "请确认消防联锁采用硬接点停机、变频器数字输入还是安全转矩关闭STO。", Severity.BLOCKING));

        List<DeviceSpec> devices = buildDevices(method, power, voltage, controlVoltage, bypass);
        List<ConnectionSpec> connections = buildConnections(method, bypass);
        return new DrawingSpec(
                "MOTOR_CONTROL_SCHEMATIC", "ENTERPRISE_ELECTRICAL_V1", "ELEC-" + loadTag + "-001",
                loadTag + " 电机控制原理图", "A3", "P0", "zh-CN", loadTag, inferDescription(text), voltage,
                3, 50, power, method, controlVoltage, local, remote, emergency, runFeedback, faultFeedback,
                remoteFeedback, fireInterlock, bypass, devices, connections, questions
        );
    }

    private List<DeviceSpec> buildDevices(StartingMethod method, Double power, Integer voltage, Integer controlVoltage, boolean bypass) {
        List<DeviceSpec> devices = new ArrayList<>();
        devices.add(new DeviceSpec("QF1", "MCCB", "SHORT_CIRCUIT_PROTECTION", Map.of("poles", "3", "voltageV", String.valueOf(voltage))));
        if (method == StartingMethod.VFD) {
            devices.add(new DeviceSpec("VFD1", "VFD", "MOTOR_SPEED_CONTROL", Map.of("ratedPowerKw", value(power), "controlVoltageV", String.valueOf(controlVoltage))));
            if (bypass) devices.add(new DeviceSpec("KM-BP", "CONTACTOR", "VFD_BYPASS", Map.of()));
        } else {
            devices.add(new DeviceSpec("KM1", "CONTACTOR", "MOTOR_SWITCHING", Map.of("coilVoltageV", String.valueOf(controlVoltage))));
            devices.add(new DeviceSpec("FR1", "OVERLOAD_RELAY", "OVERLOAD_PROTECTION", Map.of()));
        }
        devices.add(new DeviceSpec("M1", "MOTOR", "LOAD", Map.of("ratedPowerKw", value(power), "voltageV", String.valueOf(voltage))));
        return List.copyOf(devices);
    }

    private List<ConnectionSpec> buildConnections(StartingMethod method, boolean bypass) {
        List<ConnectionSpec> c = new ArrayList<>();
        c.add(new ConnectionSpec("L1/L2/L3", "QF1.IN", "P001"));
        if (method == StartingMethod.VFD) {
            c.add(new ConnectionSpec("QF1.OUT", "VFD1.IN", "P002"));
            c.add(new ConnectionSpec("VFD1.OUT", "M1.U/V/W", "P003"));
            if (bypass) c.add(new ConnectionSpec("QF1.OUT", "KM-BP.IN", "P004"));
        } else {
            c.add(new ConnectionSpec("QF1.OUT", "KM1.IN", "P002"));
            c.add(new ConnectionSpec("KM1.OUT", "FR1.IN", "P003"));
            c.add(new ConnectionSpec("FR1.OUT", "M1.U/V/W", "P004"));
        }
        c.add(new ConnectionSpec("PE", "M1.PE", "PE"));
        return List.copyOf(c);
    }

    private Double findDouble(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? Double.valueOf(m.group(1)) : null;
    }

    private Integer findInteger(Pattern pattern, String text, Integer defaultValue) {
        Matcher m = pattern.matcher(text);
        return m.find() ? Integer.valueOf(m.group(1)) : defaultValue;
    }

    private String findString(Pattern pattern, String text, String defaultValue) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1) : defaultValue;
    }

    private String inferDescription(String text) {
        if (text.contains("水泵")) return "水泵电机";
        if (text.contains("风机")) return "风机电机";
        return "三相异步电机";
    }

    private String value(Double value) { return value == null ? "TBD" : value.toString(); }
}
