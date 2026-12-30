package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/** PHASE_071_RULE_NEGATION: rule parser must respect explicit negation of emergency stop / fire interlock. */
class RequirementParserNegationTest {
    private final RequirementParserService parser = new RequirementParserService();

    @Test void negatedEmergencyStopAndFireInterlockAreFalse() {
        DrawingSpec spec = parser.parse("设备编号 P-909，380V，5.5kW水泵，直接启动，就地控制，不需要急停，不需要消防联锁。");
        assertThat(spec.emergencyStop()).isFalse();
        assertThat(spec.fireInterlock()).isFalse();
        assertThat(spec.devices()).extracting("tag").doesNotContain("ES1", "KF1_COIL");
    }

    @Test void otherNegationWordingsAreRespected() {
        assertThat(parser.parse("设备编号 F-911，380V，22kW风机，变频启动，就地控制，无需旁路，不设急停。").emergencyStop()).isFalse();
        assertThat(parser.parse("设备编号 P-920，380V，7.5kW，直接启动，就地控制，无急停。").emergencyStop()).isFalse();
        assertThat(parser.parse("设备编号 P-921，380V，7.5kW，直接启动，就地控制，无需消防联锁。").fireInterlock()).isFalse();
    }

    @Test void positiveEmergencyStopStillDetected() {
        DrawingSpec spec = parser.parse("设备编号 P-912，380V，15kW，直接启动，带急停，就地控制。");
        assertThat(spec.emergencyStop()).isTrue();
        assertThat(spec.devices()).extracting("tag").contains("ES1");
    }

    @Test void positiveFireInterlockStillDetected() {
        DrawingSpec spec = parser.parse("设备编号 F-905，380V，15kW排烟风机，变频启动，就地控制，消防联锁停机，频率给定采用4-20mA。");
        assertThat(spec.fireInterlock()).isTrue();
        assertThat(spec.devices()).extracting("tag").contains("KF1_COIL", "KF1_NC");
    }

    @Test void ruleProviderLeavesFireTypeNullWhenNegated() {
        var provider = new RuleBasedRequirementProvider(parser, new RequirementSpecValidator());
        var spec = provider.parse("设备编号 P-909，380V，5.5kW水泵，直接启动，就地控制，不需要急停，不需要消防联锁。").requirementSpec();
        assertThat(spec.emergencyStop()).isFalse();
        assertThat(spec.fireInterlock()).isFalse();
        assertThat(spec.fireInterlockType()).isNull();
    }
}
