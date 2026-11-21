package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.model.RequirementProviderType;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiCompatibleRequirementProviderTest {

    private HttpServer server;
    private RequirementAiProperties properties;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setApiKey("test-key-not-a-secret");
        properties.setModel("test-model");
        properties.setConnectTimeout(Duration.ofSeconds(1));
        properties.setReadTimeout(Duration.ofSeconds(1));
    }

    @AfterEach
    void tearDown() { server.stop(0); }

    @Test
    void shouldParseStrictStructuredJson() {
        server.createContext("/v1/chat/completions", exchange -> json(exchange, 200, completion(validSpecJson())));
        var provider = provider();
        var result = provider.parse("test requirement");
        assertThat(result.metadata().provider()).isEqualTo(RequirementProviderType.OPENAI_COMPATIBLE);
        assertThat(result.metadata().model()).isEqualTo("test-model");
        assertThat(result.requirementSpec().loadTag()).isEqualTo("F-601");
        assertThat(result.requirementSpec().bypassRequired()).isFalse();
    }

    @Test
    void shouldRejectUnknownProperty() {
        String invalid = validSpecJson().replace("\"fireInterlockType\":null", "\"fireInterlockType\":null,\"inventedField\":true");
        server.createContext("/v1/chat/completions", exchange -> json(exchange, 200, completion(invalid)));
        assertThatThrownBy(() -> provider().parse("test")).isInstanceOf(RequirementProviderException.class).hasMessageContaining("响应解析失败");
    }

    @Test
    void shouldRejectUnknownEnum() {
        String invalid = validSpecJson().replace("\"startingMethod\":\"VFD\"", "\"startingMethod\":\"MAGIC\"");
        server.createContext("/v1/chat/completions", exchange -> json(exchange, 200, completion(invalid)));
        assertThatThrownBy(() -> provider().parse("test")).isInstanceOf(RequirementProviderException.class);
    }

    @Test
    void shouldRejectEmptyContentAndHttpFailure() {
        server.createContext("/v1/chat/completions", exchange -> json(exchange, 401, "{\"error\":\"unauthorized\"}"));
        assertThatThrownBy(() -> provider().parse("test")).isInstanceOf(RequirementProviderException.class).hasMessageContaining("HTTP 401");
    }

    private OpenAiCompatibleRequirementProvider provider() {
        return new OpenAiCompatibleRequirementProvider(properties, new RequirementSpecValidator(), new ObjectMapper());
    }

    private String completion(String content) {
        try {
            return new ObjectMapper().writeValueAsString(java.util.Map.of("choices", java.util.List.of(java.util.Map.of("message", java.util.Map.of("content", content)))));
        } catch (Exception ex) { throw new RuntimeException(ex); }
    }

    private String validSpecJson() {
        return """
                {"loadTag":"F-601","description":"fan motor","voltageV":380,"phases":3,"frequencyHz":50,"ratedPowerKw":22.0,
                "startingMethod":"VFD","controlVoltageV":220,"localControl":true,"remoteControl":true,"emergencyStop":true,
                "runFeedback":true,"faultFeedback":true,"remoteModeFeedback":true,"fireInterlock":false,"bypassRequired":false,
                "vfdControlMode":"TWO_WIRE_MAINTAINED","frequencyReferenceType":"ANALOG_4_20_MA","shortCircuitCurrentKa":null,
                "dcsIoType":"UNCONFIRMED","fireInterlockType":null}
                """.replace("\n", "");
    }

    private void json(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
