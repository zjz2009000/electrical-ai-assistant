package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CircuitTopologyServiceTest {

    private RequirementParserService parser;
    private CircuitTopologyService topology;

    @BeforeEach
    void setUp() {
        SymbolLibraryService symbols = new SymbolLibraryService();
        parser = new RequirementParserService();
        topology = new CircuitTopologyService(symbols);
    }

    @Test
    void shouldProvideCompleteControlPathForLocalRemoteCircuit() {
        DrawingSpec spec = parser.parse("设备编号 P-201，380V、15kW水泵电机，直接启动，就地和DCS远程控制，带急停、运行反馈、故障反馈、远方状态。");
        assertThat(topology.hasPath(spec, "CONTROL_L", "CONTROL_N")).isTrue();
        assertThat(topology.hasPath(spec, "CONTROL_L", "KM1_COIL.A1")).isTrue();
    }

    @Test
    void shouldModelSelfHoldAsParallelNetwork() {
        DrawingSpec spec = parser.parse("设备编号 P-202，380V、15kW水泵电机，直接启动，仅就地控制。");
        assertThat(topology.hasPath(spec, "SB1.3", "KM1_HOLD.13")).isTrue();
        assertThat(topology.hasPath(spec, "SB1.4", "KM1_HOLD.14")).isTrue();
    }

    @Test
    void shouldConnectFaultFeedbackThroughFr97And98() {
        DrawingSpec spec = parser.parse("设备编号 P-203，380V、15kW水泵电机，直接启动，DCS远程控制，带故障反馈。");
        assertThat(topology.hasPath(spec, "DI_SUPPLY", "FR1_NO.97")).isTrue();
        assertThat(topology.hasPath(spec, "FR1_NO.98", "DI2.IN")).isTrue();
    }

    @Test
    void shouldHaveNoDanglingRequiredTerminalsForCompleteCircuit() {
        DrawingSpec spec = parser.parse("设备编号 P-204，380V、15kW水泵电机，直接启动，就地和DCS远程控制，带急停、运行反馈、故障反馈、远方状态。");
        assertThat(topology.findDanglingRequiredTerminals(spec)).isEmpty();
    }
}
