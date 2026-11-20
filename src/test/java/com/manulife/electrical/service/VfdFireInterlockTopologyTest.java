package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VfdFireInterlockTopologyTest {

    private RequirementParserService parser;
    private CircuitTopologyService topology;
    private RuleValidationService validator;

    @BeforeEach
    void setUp() {
        SymbolLibraryService symbols = new SymbolLibraryService();
        parser = new RequirementParserService();
        topology = new CircuitTopologyService(symbols);
        validator = new RuleValidationService(symbols, new TemplateLibraryService());
    }

    @Test
    void shouldConnectFireInterlockRelayCoilAndRemovePeFromBreakerOutput() {
        DrawingSpec spec = parser.parse("设备编号 F-301，380V、22kW风机变频控制回路，现场和DCS远程控制，带急停、运行反馈、故障反馈、远方状态和消防联锁停机，控制电源AC220V，频率给定4-20mA。");
        assertThat(spec.nets()).anySatisfy(net -> { if ("F001".equals(net.netNumber())) assertThat(net.terminals()).containsExactly("FIRE_SIGNAL", "KF1_COIL.A1"); });
        assertThat(spec.nets()).anySatisfy(net -> { if ("F002".equals(net.netNumber())) assertThat(net.terminals()).containsExactly("KF1_COIL.A2", "FIRE_COMMON"); });
        assertThat(topology.hasPath(spec, "FIRE_SIGNAL", "FIRE_COMMON")).isTrue();
        assertThat(spec.nets().stream().filter(net -> "PE".equals(net.netNumber())).findFirst().orElseThrow().terminals()).containsExactly("SOURCE.PE", "VFD1.PE", "XT1.PE", "M1.PE");
        assertThat(validator.validate(spec)).noneMatch(issue -> "E203".equals(issue.code()) && issue.message().contains("KF1_COIL"));
    }
}
