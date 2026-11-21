package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.RequirementProviderType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequirementProviderRouterTest {

    @Test
    void autoModeShouldUseRuleProviderWhenAiIsDisabled() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(false);
        RequirementProviderRouter router = router(properties);
        var result = router.parse("设备编号 F-501，380V、22kW风机变频控制，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA。", RequirementParserMode.AUTO);
        assertThat(result.metadata().provider()).isEqualTo(RequirementProviderType.RULE_BASED);
        assertThat(result.metadata().fallbackUsed()).isFalse();
        assertThat(result.requirementSpec().bypassRequired()).isFalse();
    }

    @Test
    void autoModeShouldFallbackWhenAiCallFails() {
        RequirementAiProperties properties = configuredUnavailableProperties();
        RequirementProviderRouter router = router(properties);
        var result = router.parse("设备编号 F-502，380V、22kW风机变频控制，现场控制，不需要旁路。", RequirementParserMode.AUTO);
        assertThat(result.metadata().provider()).isEqualTo(RequirementProviderType.RULE_BASED);
        assertThat(result.metadata().fallbackUsed()).isTrue();
        assertThat(result.metadata().warnings()).contains("AI解析失败，已回退到规则解析器。");
    }

    @Test
    void aiModeShouldNotSilentlyFallback() {
        RequirementAiProperties properties = configuredUnavailableProperties();
        RequirementProviderRouter router = router(properties);
        assertThatThrownBy(() -> router.parse("测试需求", RequirementParserMode.AI)).isInstanceOf(RequirementProviderException.class);
    }

    private RequirementProviderRouter router(RequirementAiProperties properties) {
        RequirementSpecValidator validator = new RequirementSpecValidator();
        RuleBasedRequirementProvider rules = new RuleBasedRequirementProvider(new RequirementParserService(), validator);
        OpenAiCompatibleRequirementProvider ai = new OpenAiCompatibleRequirementProvider(properties, validator, new ObjectMapper());
        return new RequirementProviderRouter(rules, ai);
    }

    private RequirementAiProperties configuredUnavailableProperties() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://127.0.0.1:1");
        properties.setApiKey("test-key-not-a-secret");
        properties.setModel("test-model");
        properties.setConnectTimeout(java.time.Duration.ofMillis(100));
        properties.setReadTimeout(java.time.Duration.ofMillis(100));
        return properties;
    }
}
