package com.manulife.electrical.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "electrical-ai.ai")
public class RequirementAiProperties {

    private Boolean enabled = false;
    private String baseUrl;
    private String apiKey;
    private String model;
    private String provider = "OPENAI_COMPATIBLE";
    private String authType = "BEARER";
    private Duration connectTimeout = Duration.ofSeconds(5);
    private Duration readTimeout = Duration.ofSeconds(30);
    private Integer maxRetries = 2;
    private Duration retryInitialDelay = Duration.ofMillis(500);

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getAuthType() { return authType; }
    public void setAuthType(String authType) { this.authType = authType; }
    public void validateProviderConfiguration() {
        if (!"AZURE_OPENAI".equals(provider) && !"OPENAI_COMPATIBLE".equals(provider)) throw new IllegalArgumentException("Unsupported AI provider.");
        if (!"API_KEY".equals(authType) && !"BEARER".equals(authType)) throw new IllegalArgumentException("Unsupported AI auth-type.");
        if ("AZURE_OPENAI".equals(provider) && !"API_KEY".equals(authType)) throw new IllegalArgumentException("Azure OpenAI Phase 2 requires API_KEY auth-type.");
        if ("AZURE_OPENAI".equals(provider) && (baseUrl == null || !baseUrl.trim().startsWith("https://"))) throw new IllegalArgumentException("Azure OpenAI requires an HTTPS base-url.");
        if ("AZURE_OPENAI".equals(provider) && !baseUrl.trim().replaceAll("/+$", "").endsWith("/openai/v1")) throw new IllegalArgumentException("Azure OpenAI requires a /openai/v1 base-url.");
    }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Duration getConnectTimeout() { return connectTimeout; }
    public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }
    public Duration getReadTimeout() { return readTimeout; }
    public void setReadTimeout(Duration readTimeout) { this.readTimeout = readTimeout; }

    public Integer getMaxRetries() { return maxRetries; }
    public void setMaxRetries(Integer maxRetries) { this.maxRetries = maxRetries; }
    public Duration getRetryInitialDelay() { return retryInitialDelay; }
    public void setRetryInitialDelay(Duration retryInitialDelay) { this.retryInitialDelay = retryInitialDelay; }

    public void validateRetryConfiguration() {
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) throw new IllegalArgumentException("AI connect-timeout must be positive.");
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) throw new IllegalArgumentException("AI read-timeout must be positive.");
        if (maxRetries == null || maxRetries < 0 || maxRetries > 5) throw new IllegalArgumentException("AI max-retries must be between 0 and 5.");
        if (retryInitialDelay == null || retryInitialDelay.isNegative() || retryInitialDelay.compareTo(Duration.ofSeconds(10)) > 0) throw new IllegalArgumentException("AI retry-initial-delay must be between 0 and 10s.");
    }

    public Boolean isConfigured() {
        return Boolean.TRUE.equals(enabled) && hasText(baseUrl) && hasText(apiKey) && hasText(model);
    }

    private Boolean hasText(String value) { return value != null && !value.isBlank(); }
}
