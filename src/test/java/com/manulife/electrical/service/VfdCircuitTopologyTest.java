package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VfdCircuitTopologyTest {

    private RequirementParserService parser;
    private CircuitTopologyService topology;

    @BeforeEach
    void setUp() {
        parser = new RequirementParserService();
        topology = new CircuitTopologyService(new SymbolLibraryService());
    }

    @Test
    void shouldGenerateCompleteVfdControlAndFeedbackTopology() {
        DrawingSpec spec = parser.parse("设备编号 F-201，380V、22kW排烟风机变频控制回路，现场和DCS都能启停，带急停、运行反馈、故障反馈、远方状态和消防联锁停机，不要旁路，控制电源AC220V，频率给定4-20mA。");
        assertThat(spec.devices()).extracting("tag").contains("FU1", "ES1", "SA1_CTRL", "SB1", "DO1", "KA1_COIL", "KA1_NO", "KF1_COIL", "KF1_NC", "DI1", "DI2", "DI3", "AO1", "GA1");
        assertThat(spec.nets()).extracting("netNumber").contains("C010", "D001", "D010", "D020", "D030", "A001", "A004");
        assertThat(topology.hasPath(spec, "DI_SUPPLY", "DI1.IN")).isTrue();
        assertThat(topology.hasPath(spec, "DI_SUPPLY", "DI2.IN")).isTrue();
        assertThat(topology.hasPath(spec, "AO1.OUT+", "VFD1.AI1")).isTrue();
    }

    @Test
    void shouldAskForFrequencyReferenceWhenMissing() {
        DrawingSpec spec = parser.parse("设备编号 F-202，380V、22kW风机变频回路，现场和DCS都能启停。");
        assertThat(spec.openQuestions()).anyMatch(question -> "frequencyReferenceType".equals(question.field()));
    }
}
