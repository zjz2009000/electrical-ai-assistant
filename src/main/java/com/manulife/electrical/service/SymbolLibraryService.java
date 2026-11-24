package com.manulife.electrical.service;

import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SymbolLibraryService {

    private final Map<String, SymbolDefinition> symbols;

    public SymbolLibraryService() {
        Map<String, SymbolDefinition> definitions = new LinkedHashMap<>();
        add(definitions, symbol("IEC_QF_3P", "QF_3P", "三极断路器", "POWER", 24.0, 18.0, List.of("IN", "OUT"), List.of("TAG", "RATING", "ICU")));
        add(definitions, symbol("IEC_FUSE", "FUSE", "控制熔断器", "CONTROL", 14.0, 8.0, List.of("1", "2"), List.of("TAG", "RATING")));
        add(definitions, symbol("IEC_KM_MAIN_3P", "KM_MAIN_3P", "接触器主触点", "POWER", 24.0, 18.0, List.of("IN", "OUT"), List.of("TAG", "RATING")));
        add(definitions, symbol("IEC_KM_COIL", "KM_COIL", "接触器线圈", "CONTROL", 22.0, 12.0, List.of("A1", "A2"), List.of("TAG", "COIL_VOLTAGE")));
        add(definitions, symbol("IEC_KM_NO", "KM_NO", "接触器常开辅助触点", "CONTROL", 18.0, 10.0, List.of("13", "14"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_FR_3P", "FR_3P", "热继电器主回路", "POWER", 24.0, 18.0, List.of("IN", "OUT"), List.of("TAG", "SETTING")));
        add(definitions, symbol("IEC_FR_NC", "FR_NC", "热继电器常闭触点", "CONTROL", 18.0, 10.0, List.of("95", "96"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_FR_NO", "FR_NO", "热继电器故障常开触点", "CONTROL", 18.0, 10.0, List.of("97", "98"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_PB_NC", "PB_NC", "常闭按钮", "CONTROL", 18.0, 10.0, List.of("1", "2"), List.of("TAG", "FUNCTION")));
        add(definitions, symbol("IEC_PB_NO", "PB_NO", "常开按钮", "CONTROL", 18.0, 10.0, List.of("3", "4"), List.of("TAG", "FUNCTION")));
        add(definitions, symbol("IEC_ESTOP_NC", "ESTOP_NC", "急停常闭触点", "SAFETY", 20.0, 10.0, List.of("1", "2"), List.of("TAG", "FUNCTION")));
        add(definitions, symbol("IEC_SELECTOR_LR", "SELECTOR_LR", "就地/远方选择开关", "CONTROL", 24.0, 14.0, List.of("C", "L", "R"), List.of("TAG", "POSITIONS")));
        add(definitions, symbol("IEC_SELECTOR_REMOTE_NO", "SELECTOR_REMOTE_NO", "远方位置反馈触点", "CONTROL", 18.0, 10.0, List.of("13", "14"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_RELAY_COIL", "RELAY_COIL", "中间继电器线圈", "CONTROL", 22.0, 12.0, List.of("A1", "A2"), List.of("TAG", "COIL_VOLTAGE")));
        add(definitions, symbol("IEC_RELAY_NO", "RELAY_NO", "中间继电器常开触点", "CONTROL", 18.0, 10.0, List.of("13", "14"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_RELAY_NC", "RELAY_NC", "中间继电器常闭触点", "CONTROL", 18.0, 10.0, List.of("21", "22"), List.of("TAG", "CROSS_REF")));
        add(definitions, symbol("IEC_MOTOR_3P", "MOTOR_3P", "三相电机", "LOAD", 24.0, 24.0, List.of("U/V/W", "PE"), List.of("TAG", "POWER", "VOLTAGE")));
        add(definitions, symbol("IEC_VFD", "VFD", "变频器", "DRIVE", 34.0, 28.0,
                List.of("IN", "OUT", "PE", "DI_RUN", "DI_STOP", "DI_FAULT", "STO_A", "STO_B", "RO_RUN_COM", "RO_RUN_NO", "RO_FAULT_COM", "RO_FAULT_NO", "AI1", "ACOM"),
                List.of("TAG", "POWER", "MODEL")));
        add(definitions, symbol("IEC_ANALOG_ISOLATOR", "ANALOG_ISOLATOR", "模拟量隔离器", "CONTROL", 24.0, 14.0, List.of("IN+", "IN-", "OUT+", "OUT-"), List.of("TAG", "SIGNAL")));
        add(definitions, symbol("IEC_TERMINAL", "TERMINAL", "端子排", "TERMINAL", 12.0, 10.0, List.of("IN", "OUT", "PE"), List.of("TAG", "NUMBER")));
        add(definitions, symbol("DCS_DI", "DCS_DI", "DCS数字量输入", "DCS", 26.0, 12.0, List.of("IN", "COM"), List.of("TAG", "CHANNEL", "SIGNAL", "INPUT_TYPE")));
        add(definitions, symbol("DCS_DO", "DCS_DO", "DCS数字量输出", "DCS", 26.0, 12.0, List.of("OUT", "COM"), List.of("TAG", "CHANNEL", "SIGNAL", "OUTPUT_TYPE")));
        add(definitions, symbol("DCS_AO", "DCS_AO", "DCS模拟量输出", "DCS", 26.0, 12.0, List.of("OUT+", "OUT-", "SHIELD"), List.of("TAG", "CHANNEL", "SIGNAL", "RANGE")));
        symbols = Collections.unmodifiableMap(definitions);
    }

    public List<SymbolDefinition> findAll() { return List.copyOf(symbols.values()); }
    public SymbolDefinition get(String id) { SymbolDefinition symbol = symbols.get(id); if (symbol == null) throw new IllegalArgumentException("Unknown symbol: " + id); return symbol; }
    private SymbolDefinition symbol(String id, String blockName, String displayName, String category, Double width, Double height, List<String> terminals, List<String> attributes) { return new SymbolDefinition(id, blockName, displayName, category, width, height, terminals, attributes); }
    private void add(Map<String, SymbolDefinition> definitions, SymbolDefinition symbol) { definitions.put(symbol.id(), symbol); }
}
