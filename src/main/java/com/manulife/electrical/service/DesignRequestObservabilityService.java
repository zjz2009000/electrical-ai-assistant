package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementParseMetadata;
import com.manulife.electrical.model.RequirementParserMode;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class DesignRequestObservabilityService {

    private static final Logger log = LoggerFactory.getLogger(DesignRequestObservabilityService.class);
    private final MeterRegistry meterRegistry;

    public DesignRequestObservabilityService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void success(RequirementParserMode mode, RequirementParseMetadata metadata, long elapsedNanos) {
        String provider = metadata.provider().name();
        String fallback = Boolean.TRUE.equals(metadata.fallbackUsed()) ? "true" : "false";
        Timer.builder("electrical.ai.design.duration")
                .description("Design request duration")
                .tag("mode", mode.name()).tag("provider", provider).tag("outcome", "success")
                .register(meterRegistry).record(Duration.ofNanos(elapsedNanos));
        Counter.builder("electrical.ai.design.requests")
                .tag("mode", mode.name()).tag("provider", provider).tag("fallback", fallback).tag("outcome", "success")
                .register(meterRegistry).increment();
        log.info("design_request outcome=success mode={} provider={} model={} fallback={} elapsedMs={}",
                mode, provider, safeModel(metadata.model()), fallback, elapsedNanos / 1_000_000);
    }

    public void failure(RequirementParserMode mode, RuntimeException exception, long elapsedNanos) {
        String category = exception instanceof RequirementProviderUnavailableException ? "unavailable"
                : exception instanceof RequirementProviderException ? "provider_error" : "application_error";
        Timer.builder("electrical.ai.design.duration")
                .tag("mode", mode.name()).tag("provider", "UNKNOWN").tag("outcome", category)
                .register(meterRegistry).record(Duration.ofNanos(elapsedNanos));
        Counter.builder("electrical.ai.design.requests")
                .tag("mode", mode.name()).tag("provider", "UNKNOWN").tag("fallback", "false").tag("outcome", category)
                .register(meterRegistry).increment();
        log.warn("design_request outcome={} mode={} exceptionType={} elapsedMs={}",
                category, mode, exception.getClass().getSimpleName(), elapsedNanos / 1_000_000);
    }

    private String safeModel(String model) { return model == null || model.isBlank() ? "none" : model.replaceAll("[^A-Za-z0-9._-]", "_"); }
}
