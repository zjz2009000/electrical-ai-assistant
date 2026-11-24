package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementParserServiceTest {

    private RequirementParserService parser;

    @BeforeEach
    void setUp() {
        parser = new RequirementParserService();
    }

    @Test
    void shouldGenerateLocalOnlyCircuitWithoutRemoteDevices() {
        DrawingSpec spec = parser.parse("设备编号 P-101，380V、15kW水泵电机，直接启动，仅就地控制，带急停、运行反馈。");
        assertThat(spec.localControl()).isTrue();
        assertThat(spec.remoteControl()).isFalse();
        assertThat(spec.devices()).extracting("tag").contains("SB1", "KM1_COIL").doesNotContain("SA1_CTRL", "KA1_COIL", "DO1");
        assertThat(spec.nets()).flatExtracting("terminals").doesNotContain("SA1_CTRL.C", "KA1_NO.13");
    }

    @Test
    void shouldGenerateRemoteOnlyCircuitWithoutLocalDevices() {
        DrawingSpec spec = parser.parse("设备编号 P-102，380V、15kW水泵电机，直接启动，仅DCS远程控制，带故障反馈。");
        assertThat(spec.localControl()).isFalse();
        assertThat(spec.remoteControl()).isTrue();
        assertThat(spec.devices()).extracting("tag").contains("KA1_COIL", "KA1_NO", "DO1").doesNotContain("SB1", "SA1_CTRL");
        assertThat(spec.nets()).flatExtracting("terminals").contains("KA1_NO.13", "KA1_NO.14").doesNotContain("SB1.3");
    }

    @Test
    void shouldGenerateCombinedLocalRemoteCircuit() {
        DrawingSpec spec = parser.parse("设备编号 P-103，380V、15kW水泵电机，直接启动，就地和DCS远程控制，带急停、运行反馈、故障反馈、远方状态。");
        assertThat(spec.devices()).extracting("tag").contains("SA1_CTRL", "SA1_REMOTE", "SB1", "KA1_COIL", "KA1_NO", "FR1_NO", "DI1", "DI2", "DI3");
        assertThat(spec.nets()).anySatisfy(net -> {
            if ("C006".equals(net.netNumber())) assertThat(net.terminals()).containsExactly("SA1_CTRL.L", "SB1.3", "KM1_HOLD.13");
        });
    }

    @Test
    void shouldReturnBlockingQuestionWhenPowerMissing() {
        DrawingSpec spec = parser.parse("设备编号 P-104，水泵电机，仅就地控制。");
        assertThat(spec.ratedPowerKw()).isNull();
        assertThat(spec.openQuestions()).anyMatch(question -> "ratedPowerKw".equals(question.field()));
    }
    @Test
    void explicitVfdShieldRequirementShouldHaveNoBlockingOpenQuestions() {
        DrawingSpec spec = parser.parse("设备编号 F-901，380V、22kW风机变频控制回路，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA，模拟量电缆屏蔽层在控制柜侧单点接地，现场侧绝缘悬空。");
        assertThat(spec.openQuestions()).noneMatch(question -> question.severity().name().equals("BLOCKING"));
        assertThat(spec.openQuestions()).anyMatch(question -> "shortCircuitCurrentKa".equals(question.field()) && question.severity().name().equals("WARNING"));
        assertThat(spec.openQuestions()).noneMatch(question -> "dcsIoType".equals(question.field()));
    }
}
