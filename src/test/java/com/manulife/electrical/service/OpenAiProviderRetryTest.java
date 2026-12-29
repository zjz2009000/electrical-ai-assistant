package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiProviderRetryTest {
    @Test
    void retries503OnlyTwiceAndKeepsExplicitAiFailure() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            byte[] body = "temporary unavailable".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(503, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        try {
            RequirementAiProperties properties = properties(server.getAddress().getPort());
            OpenAiCompatibleRequirementProvider provider = new OpenAiCompatibleRequirementProvider(properties, new RequirementSpecValidator(), new ObjectMapper());
            assertThatThrownBy(() -> provider.parse("test requirement")).isInstanceOf(RequirementProviderException.class).hasMessageContaining("HTTP 503");
            assertThat(calls.get()).isEqualTo(3);
        } finally { server.stop(0); }
    }

    @Test
    void doesNotRetry400() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            byte[] body = "bad request".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, body.length);
            try (var output = exchange.getResponseBody()) { output.write(body); }
        });
        server.start();
        try {
            RequirementAiProperties properties = properties(server.getAddress().getPort());
            OpenAiCompatibleRequirementProvider provider = new OpenAiCompatibleRequirementProvider(properties, new RequirementSpecValidator(), new ObjectMapper());
            assertThatThrownBy(() -> provider.parse("test requirement")).isInstanceOf(RequirementProviderException.class).hasMessageContaining("HTTP 400");
            assertThat(calls.get()).isEqualTo(1);
        } finally { server.stop(0); }
    }

    @Test
    void rejectsInvalidRetryConfiguration() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setMaxRetries(-1);
        assertThatThrownBy(properties::validateRetryConfiguration).isInstanceOf(IllegalArgumentException.class);
        properties.setMaxRetries(2);
        properties.setReadTimeout(Duration.ZERO);
        assertThatThrownBy(properties::validateRetryConfiguration).isInstanceOf(IllegalArgumentException.class);
    }

    private RequirementAiProperties properties(Integer port) {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://127.0.0.1:" + port);
        properties.setApiKey("test-key-not-a-secret");
        properties.setModel("test-model");
        properties.setMaxRetries(2);
        properties.setRetryInitialDelay(Duration.ofMillis(1));
        return properties;
    }
}