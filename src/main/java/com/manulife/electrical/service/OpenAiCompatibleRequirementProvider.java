package com.manulife.electrical.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.model.RequirementParseMetadata;
import com.manulife.electrical.model.RequirementParseResult;
import com.manulife.electrical.model.RequirementProviderType;
import com.manulife.electrical.model.RequirementSpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.time.Duration;

@Service
public class OpenAiCompatibleRequirementProvider implements RequirementProvider {

    private static final String SYSTEM_PROMPT = """
            You extract electrical motor-control requirements into JSON.
            Return exactly one JSON object and no markdown.
            Use only fields defined by RequirementSpec.
            STRICT_REQUIREMENT_SPEC_FIELDS_V071: Return exactly these JSON property names, spelled and cased exactly as shown. Do not add aliases, explanations, wrappers, or extra keys.
            String fields: loadTag, description, dcsIoType, fireInterlockType.
            Integer fields: voltageV, phases, frequencyHz, controlVoltageV.
            Double fields (JSON numbers): ratedPowerKw, shortCircuitCurrentKa.
            Boolean fields (JSON true/false): localControl, remoteControl, emergencyStop, runFeedback, faultFeedback, remoteModeFeedback, fireInterlock, bypassRequired.
            Enum fields: startingMethod, vfdControlMode, frequencyReferenceType.
            The equipment identifier (for example F-901) MUST be mapped to loadTag. NEVER output equipmentId, equipmentCode, deviceId, tag, or equipmentName.
            Voltage in volts MUST be mapped to voltageV; rated motor power in kW MUST be mapped to ratedPowerKw.
            If the user says no bypass, output bypassRequired=false. If 4-20mA is specified, output frequencyReferenceType=ANALOG_4_20_MA.
            Do not infer unspecified engineering facts. Unknown values must be JSON null, not strings such as "null", "unknown", or "N/A".
            dcsIoType and fireInterlockType are String fields, not Java enum fields; if known, use the permitted uppercase values listed below.
            Every property should appear once; return a flat JSON object only.
            Unknown or missing facts must be null. Never guess shortCircuitCurrentKa, dcsIoType, or fireInterlockType.
            Do not interpret a mention of bypass as requiring bypass. Respect negations such as 不需要旁路, 无需旁路, 不设旁路.
            Ordinary stop or fire stop must never be treated as STO unless STO is explicit.
            Enum values:
            startingMethod: DOL, VFD
            vfdControlMode: TWO_WIRE_MAINTAINED, THREE_WIRE_PULSE, or null
            frequencyReferenceType: ANALOG_4_20_MA, ANALOG_0_10_V, FIELDBUS, LOCAL_KEYPAD, UNCONFIRMED, or null
            dcsIoType: DRY_CONTACT, WET_CONTACT_24VDC, UNCONFIRMED, or null
            fireInterlockType: NORMAL_DI, STO, UNCONFIRMED, or null
            """;

    private final RequirementAiProperties properties;
    private final RequirementSpecValidator validator;
    private final ObjectMapper transportMapper;
    private final ObjectMapper strictMapper;
    private final HttpClient httpClient;

    @Autowired
    public OpenAiCompatibleRequirementProvider(RequirementAiProperties properties, RequirementSpecValidator validator, ObjectMapper objectMapper) {
        this(properties, validator, objectMapper, HttpClient.newBuilder().connectTimeout(properties.getConnectTimeout()).build());
    }

    OpenAiCompatibleRequirementProvider(RequirementAiProperties properties, RequirementSpecValidator validator, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.validator = validator;
        this.transportMapper = objectMapper;
        this.strictMapper = objectMapper.copy()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS);
        this.httpClient = httpClient;
    }

    public Boolean isAvailable() { return properties.isConfigured(); }

    @Override
    public RequirementParseResult parse(String requirement) {
        if (requirement == null || requirement.isBlank()) throw new IllegalArgumentException("requirement不能为空。");
        if (!isAvailable()) throw new RequirementProviderUnavailableException("AI Provider未启用或配置不完整。");
        properties.validateRetryConfiguration();
        properties.validateProviderConfiguration();
        try {
            String requestBody = transportMapper.writeValueAsString(Map.of(
                    "model", properties.getModel(),
                    "temperature", 0,
                    "response_format", Map.of("type", "json_object"),
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", requirement)
                    )
            ));
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(resolveEndpoint())
                    .timeout(properties.getReadTimeout())

                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    ;
            // AZURE_OPENAI_PHASE2: never log the key or its request header.
            if ("API_KEY".equals(properties.getAuthType())) requestBuilder.header("api-key", properties.getApiKey());
            else requestBuilder.header("Authorization", "Bearer " + properties.getApiKey());
            HttpRequest request = requestBuilder.build();
            HttpResponse<String> response = sendWithRetry(request);
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RequirementProviderException("AI Provider调用失败，HTTP " + response.statusCode() + "。");
            }
            RequirementSpec spec = strictMapper.readValue(extractContent(response.body()), RequirementSpec.class);
            validator.requireValid(spec);
            return new RequirementParseResult(spec, new RequirementParseMetadata(
                    RequirementProviderType.OPENAI_COMPATIBLE, properties.getModel(), false, List.of()));
        } catch (RequirementProviderException | IllegalArgumentException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RequirementProviderException("AI Provider调用被中断。", ex);
        } catch (IOException ex) {
            throw new RequirementProviderException("AI Provider调用或响应解析失败。", ex);
        }
    }

    // PHASE_071_RETRY: retry only transient HTTP statuses, not arbitrary I/O errors.
    private HttpResponse<String> sendWithRetry(HttpRequest request) throws IOException, InterruptedException {
        Integer maxRetries = properties.getMaxRetries();
        Duration delay = properties.getRetryInitialDelay();
        for (Integer attempt = 0; ; attempt++) {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            Integer status = response.statusCode();
            if (attempt >= maxRetries || (status != 429 && status != 502 && status != 503 && status != 504)) return response;
            Long waitMillis = Math.min(10000L, delay.toMillis() * (1L << attempt));
            if (waitMillis > 0) Thread.sleep(waitMillis);
        }
    }
    private URI resolveEndpoint() {
        String baseUrl = properties.getBaseUrl().trim().replaceAll("/+$", "");
        if (baseUrl.endsWith("/chat/completions")) return URI.create(baseUrl);
        if (baseUrl.endsWith("/openai/v1")) return URI.create(baseUrl + "/chat/completions");
        return URI.create(baseUrl + "/v1/chat/completions");
    }
    private String extractContent(String responseBody) throws JsonProcessingException {
        JsonNode root = transportMapper.readTree(responseBody);
        JsonNode content = root.path("choices").path(0).path("message").path("content");
        if (!content.isTextual() || content.asText().isBlank()) throw new RequirementProviderException("AI Provider返回空的结构化内容。");
        String value = content.asText().trim();
        if (value.startsWith("```")) throw new RequirementProviderException("AI Provider未遵守纯JSON输出约束。");
        return value;
    }
}
