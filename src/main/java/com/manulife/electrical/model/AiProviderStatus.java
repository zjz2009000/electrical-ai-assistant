package com.manulife.electrical.model;

public record AiProviderStatus(
        Boolean enabled,
        Boolean configured,
        String provider,
        String model,
        String endpointHost,
        Integer connectTimeoutSeconds,
        Integer readTimeoutSeconds
) {}
