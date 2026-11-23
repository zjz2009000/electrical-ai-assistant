package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParseMetadata;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.RequirementProviderType;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DesignRequestObservabilityServiceTest {

    @Test
    void shouldRecordOnlyBoundedMetricTags() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        DesignRequestObservabilityService service = new DesignRequestObservabilityService(registry);
        service.success(RequirementParserMode.AUTO,
                new RequirementParseMetadata(RequirementProviderType.RULE_BASED, null, true, List.of("fallback")), 2_000_000L);

        var counter = registry.find("electrical.ai.design.requests")
                .tag("mode", "AUTO").tag("provider", "RULE_BASED").tag("fallback", "true").tag("outcome", "success").counter();
        assertThat(counter).isNotNull();
        assertThat(counter.count()).isEqualTo(1.0);
        assertThat(counter.getId().getTags()).extracting("key")
                .containsExactlyInAnyOrder("mode", "provider", "fallback", "outcome")
                .doesNotContain("requirement", "loadTag", "correlationId", "exceptionMessage");
    }
}
