package com.manulife.electrical.health;

import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.service.AiProviderStatusService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;

import static org.assertj.core.api.Assertions.assertThat;

class AiProviderHealthIndicatorTest {

    @Test
    void disabledProviderShouldBeUp() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(false);
        var health = new AiProviderHealthIndicator(new AiProviderStatusService(properties)).health();
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).doesNotContainKey("apiKey");
    }

    @Test
    void enabledButIncompleteProviderShouldBeDown() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("https://approved.example.com");
        var health = new AiProviderHealthIndicator(new AiProviderStatusService(properties)).health();
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("reason", "enabled_but_incomplete");
    }

    @Test
    void fullyConfiguredProviderShouldBeUpWithoutSecret() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("https://approved.example.com/api");
        properties.setApiKey("secret-test-key");
        properties.setModel("approved-model");
        var health = new AiProviderHealthIndicator(new AiProviderStatusService(properties)).health();
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails().toString()).doesNotContain("secret-test-key");
    }
}
