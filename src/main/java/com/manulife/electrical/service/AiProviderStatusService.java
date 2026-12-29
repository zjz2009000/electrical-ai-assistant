package com.manulife.electrical.service;

import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.model.AiProviderStatus;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
public class AiProviderStatusService {

    private final RequirementAiProperties properties;

    public AiProviderStatusService(RequirementAiProperties properties) {
        this.properties = properties;
    }

    public AiProviderStatus status() {
        return new AiProviderStatus(
                properties.getEnabled(),
                properties.isConfigured(),
                properties.getProvider(),
                properties.getModel(),
                endpointHost(),
                Math.toIntExact(properties.getConnectTimeout().toSeconds()),
                Math.toIntExact(properties.getReadTimeout().toSeconds())
        );
    }

    private String endpointHost() {
        if (properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) return null;
        try { return URI.create(properties.getBaseUrl().trim()).getHost(); }
        catch (IllegalArgumentException ex) { return "INVALID"; }
    }
}
