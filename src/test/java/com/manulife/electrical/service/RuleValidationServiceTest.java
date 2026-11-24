package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.NetSpec;
import com.manulife.electrical.model.ValidationIssue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RuleValidationServiceTest {

    private RequirementParserService parser;
    private RuleValidationService validator;

    @BeforeEach
    void setUp() {
        SymbolLibraryService symbols = new SymbolLibraryService();
        parser = new RequirementParserService();
        validator = new RuleValidationService(symbols, new TemplateLibraryService());
    }

    @Test
    void validTopologyShouldNotContainStructuralErrors() {
        DrawingSpec spec = parser.parse("设备编号 P-301，380V、15kW水泵电机，直接启动，就地和DCS远程控制，带急停、运行反馈、故障反馈、远方状态。");
        assertThat(codes(validator.validate(spec))).doesNotContain("E201", "E202", "E204", "E205", "E206", "E107", "E108", "E109", "E110");
    }

    @Test
    void shouldDetectDuplicateNetNumber() {
        DrawingSpec base = parser.parse("设备编号 P-302，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec(base.nets().get(0).netNumber(), "CONTROL", List.of("CONTROL_L", "CONTROL_N")));
        assertThat(codes(validator.validate(copyWithNets(base, nets)))).contains("E201");
    }

    @Test
    void shouldDetectUnknownDevice() {
        DrawingSpec base = parser.parse("设备编号 P-303，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec("BAD01", "CONTROL", List.of("CONTROL_L", "UNKNOWN.A1")));
        assertThat(codes(validator.validate(copyWithNets(base, nets)))).contains("E205");
    }

    @Test
    void shouldDetectUnknownTerminal() {
        DrawingSpec base = parser.parse("设备编号 P-304，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec("BAD02", "CONTROL", List.of("CONTROL_L", "KM1_COIL.X1")));
        assertThat(codes(validator.validate(copyWithNets(base, nets)))).contains("E206");
    }

    @Test
    void validSingleEndedShieldGroundShouldPass() {
        DrawingSpec base = parser.parse("设备编号 P-305，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec("SH001", "SHIELD", List.of("AO1.SHIELD", "DCS_EARTH")));
        assertThat(codes(validator.validate(copyWithNets(base, nets))))
                .doesNotContain("E301", "E302", "E303", "E304");
    }

    @Test
    void shieldWithoutDcsEarthShouldBeRejected() {
        DrawingSpec base = parser.parse("设备编号 P-306，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec("SH002", "SHIELD", List.of("AO1.SHIELD", "CONTROL_N")));
        assertThat(codes(validator.validate(copyWithNets(base, nets))))
                .contains("E302", "E304");
    }

    @Test
    void shieldConnectedAtFieldSideShouldBeRejected() {
        DrawingSpec base = parser.parse("设备编号 P-307，380V、15kW水泵电机，直接启动，仅就地控制。");
        List<NetSpec> nets = new ArrayList<>(base.nets());
        nets.add(new NetSpec("SH003", "SHIELD", List.of("AO1.SHIELD", "DCS_EARTH", "M1.PE")));
        assertThat(codes(validator.validate(copyWithNets(base, nets))))
                .contains("E304");
    }
    @Test
    void analogShieldTopologyShouldNotContainStructuralErrors() {
        DrawingSpec spec = parser.parse("设备编号 F-901，22kW 380V 变频风机，DCS给定4-20mA频率，现场和远程控制，模拟量电缆屏蔽层在控制柜侧单点接地，现场侧绝缘悬空。");
        assertThat(spec.nets()).anySatisfy(net -> {
            if ("SH001".equals(net.netNumber())) {
                assertThat(net.terminals()).containsExactly("AO1.SHIELD", "DCS_EARTH");
            }
        });
        assertThat(codes(validator.validate(spec)))
                .doesNotContain("E204", "E205", "E206", "E301", "E302", "E303", "E304");
    }
    private List<String> codes(List<ValidationIssue> issues) {
        return issues.stream().map(ValidationIssue::code).toList();
    }

    private DrawingSpec copyWithNets(DrawingSpec value, List<NetSpec> nets) {
        return new DrawingSpec(value.templateId(), value.standardProfile(), value.drawingNumber(), value.title(), value.paperSize(), value.revision(), value.loadTag(), value.description(), value.voltageV(), value.phases(), value.frequencyHz(), value.ratedPowerKw(), value.startingMethod(), value.controlVoltageV(), value.localControl(), value.remoteControl(), value.emergencyStop(), value.runFeedback(), value.faultFeedback(), value.remoteModeFeedback(), value.fireInterlock(), value.bypassRequired(), value.devices(), value.connections(), List.copyOf(nets), value.openQuestions());
    }
}
