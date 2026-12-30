package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiProviderMetricsTest {
    @Test void recordsRetryAndBoundedTagsWithoutCredentials() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            byte[] bytes = "unavailable".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(503, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            var registry = new SimpleMeterRegistry();
            var provider = new OpenAiCompatibleRequirementProvider(properties(server.getAddress().getPort()), new RequirementSpecValidator(), new ObjectMapper(), java.net.http.HttpClient.newHttpClient(), registry);
            assertThatThrownBy(() -> provider.parse("test")).isInstanceOf(RequirementProviderException.class);
            assertThat(calls.get()).isEqualTo(3);
            assertThat(registry.find("electrical.ai.provider.requests").tag("httpCategory", "server_error").counter().count()).isEqualTo(1.0);
            assertThat(registry.find("electrical.ai.provider.retries").counter().count()).isEqualTo(2.0);
            assertThat(registry.find("electrical.ai.provider.duration").timer().count()).isEqualTo(1L);
            assertThat(registry.find("electrical.ai.provider.requests").counter().getId().getTags()).extracting("key")
                    .containsExactlyInAnyOrder("provider", "outcome", "httpCategory");
        } finally { server.stop(0); }
    }

    @Test void recordsOnlyReportedUsageTokens() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] bytes = "{\"choices\":[{\"message\":{\"content\":\"{}\"}}],\"usage\":{\"prompt_tokens\":12,\"completion_tokens\":7}}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            var registry = new SimpleMeterRegistry();
            var provider = new OpenAiCompatibleRequirementProvider(properties(server.getAddress().getPort()), new RequirementSpecValidator(), new ObjectMapper(), java.net.http.HttpClient.newHttpClient(), registry);
            assertThatThrownBy(() -> provider.parse("test")).isInstanceOf(RuntimeException.class);
            assertThat(registry.find("electrical.ai.provider.tokens").tag("type", "prompt").counter().count()).isEqualTo(12.0);
            assertThat(registry.find("electrical.ai.provider.tokens").tag("type", "completion").counter().count()).isEqualTo(7.0);
        } finally { server.stop(0); }
    }

    // PHASE_071_METRICS_HARDENING: non-retryable status and no-HTTP-response paths.
    @Test void doesNotRetryClientErrorAndTagsClientError() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            calls.incrementAndGet();
            byte[] bytes = "bad request".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            var registry = new SimpleMeterRegistry();
            var provider = new OpenAiCompatibleRequirementProvider(properties(server.getAddress().getPort()), new RequirementSpecValidator(), new ObjectMapper(), java.net.http.HttpClient.newHttpClient(), registry);
            assertThatThrownBy(() -> provider.parse("test")).isInstanceOf(RequirementProviderException.class);
            assertThat(calls.get()).isEqualTo(1);
            assertThat(registry.find("electrical.ai.provider.requests").tag("outcome", "provider_error").tag("httpCategory", "client_error").counter().count()).isEqualTo(1.0);
            assertThat(registry.find("electrical.ai.provider.retries").counter()).isNull();
            assertThat(registry.find("electrical.ai.provider.tokens").counter()).isNull();
        } finally { server.stop(0); }
    }

    @Test void recordsNoHttpResponseWhenConnectionRefused() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        Integer port = server.getAddress().getPort();
        server.stop(0);
        var registry = new SimpleMeterRegistry();
        var provider = new OpenAiCompatibleRequirementProvider(properties(port), new RequirementSpecValidator(), new ObjectMapper(), java.net.http.HttpClient.newHttpClient(), registry);
        assertThatThrownBy(() -> provider.parse("test")).isInstanceOf(RequirementProviderException.class);
        assertThat(registry.find("electrical.ai.provider.requests").tag("outcome", "io_or_json_error").tag("httpCategory", "no_http_response").counter().count()).isEqualTo(1.0);
        assertThat(registry.find("electrical.ai.provider.duration").timer().count()).isEqualTo(1L);
        assertThat(registry.find("electrical.ai.provider.retries").counter()).isNull();
    }

    private RequirementAiProperties properties(Integer port) {
        var p = new RequirementAiProperties();
        p.setEnabled(true); p.setBaseUrl("http://127.0.0.1:" + port); p.setApiKey("fake-test-key"); p.setModel("mock");
        p.setMaxRetries(2); p.setRetryInitialDelay(Duration.ofMillis(1));
        return p;
    }
}