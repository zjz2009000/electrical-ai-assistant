package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.RequirementProviderType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequirementProviderRouterTest {

    private RequirementProviderRouter router;

    @BeforeEach
    void setUp() {
        RuleBasedRequirementProvider provider = new RuleBasedRequirementProvider(new RequirementParserService(), new RequirementSpecValidator());
        router = new RequirementProviderRouter(provider);
    }

    @Test
    void autoModeShouldUseDeterministicRuleProvider() {
        var result = router.parse("设备编号 F-501，380V、22kW风机变频控制，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA。", RequirementParserMode.AUTO);
        assertThat(result.metadata().provider()).isEqualTo(RequirementProviderType.RULE_BASED);
        assertThat(result.metadata().fallbackUsed()).isFalse();
        assertThat(result.requirementSpec().loadTag()).isEqualTo("F-501");
        assertThat(result.requirementSpec().bypassRequired()).isFalse();
        assertThat(result.requirementSpec().frequencyReferenceType()).hasToString("ANALOG_4_20_MA");
    }

    @Test
    void aiModeShouldFailClosedUntilProviderIsConfigured() {
        assertThatThrownBy(() -> router.parse("测试需求", RequirementParserMode.AI))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AI Provider尚未配置");
    }
}
