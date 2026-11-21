package com.manulife.electrical.health;

import com.manulife.electrical.model.AiProviderStatus;
import com.manulife.electrical.service.AiProviderStatusService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("aiProvider")
public class AiProviderHealthIndicator implements HealthIndicator {

    private final AiProviderStatusService statusService;

    public AiProviderHealthIndicator(AiProviderStatusService statusService) { this.statusService = statusService; }

    @Override
    public Health health() {
        AiProviderStatus status = statusService.status();
        Health.Builder builder = Boolean.TRUE.equals(status.enabled()) && !Boolean.TRUE.equals(status.configured())
                ? Health.down().withDetail("reason", "enabled_but_incomplete") : Health.up();
        return builder.withDetail("enabled", status.enabled())
                .withDetail("configured", status.configured())
                .withDetail("provider", status.provider())
                .withDetail("model", status.model() == null ? "none" : status.model())
                .withDetail("endpointHost", status.endpointHost() == null ? "none" : status.endpointHost())
                .build();
    }
}
