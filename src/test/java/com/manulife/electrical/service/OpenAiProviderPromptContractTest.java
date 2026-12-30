package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** PHASE_071_BOOLEAN_NULL: offline prompt contract checks (mock HTTP, no real model call). */
class OpenAiProviderPromptContractTest {
    @Test void promptRequiresNullForUnmentionedBooleans() throws Exception {
        String body = captureRequestBody();
        assertThat(body).contains("PHASE_071_BOOLEAN_NULL");
        assertThat(body).contains("If a Boolean function is not mentioned at all, output null.");
        assertThat(body).contains("Never output false merely because a function is not mentioned.");
    }

    @Test void promptKeepsExistingStrictRules() throws Exception {
        String body = captureRequestBody();
        assertThat(body).contains("STRICT_REQUIREMENT_SPEC_FIELDS_V071");
        assertThat(body).contains("Unknown or missing facts must be null.");
        assertThat(body).contains("Respect negations");
        assertThat(body).contains("must never be treated as STO unless STO is explicit");
        assertThat(body).contains("\"temperature\":0");
    }

    private String captureRequestBody() throws Exception {
        AtomicReference<String> captured = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            captured.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = "bad request".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            var p = new RequirementAiProperties();
            p.setEnabled(true); p.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort()); p.setApiKey("fake-test-key"); p.setModel("mock");
            p.setMaxRetries(2); p.setRetryInitialDelay(Duration.ofMillis(1));
            var provider = new OpenAiCompatibleRequirementProvider(p, new RequirementSpecValidator(), new ObjectMapper(), java.net.http.HttpClient.newHttpClient(), new SimpleMeterRegistry());
            assertThatThrownBy(() -> provider.parse("fictitious contract test")).isInstanceOf(RequirementProviderException.class);
        } finally { server.stop(0); }
        assertThat(captured.get()).isNotNull();
        return captured.get();
    }
}
