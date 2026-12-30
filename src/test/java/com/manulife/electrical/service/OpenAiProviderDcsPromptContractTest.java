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

/** PHASE_071_DCS_REMOTE: offline prompt contract check (mock HTTP, no real model call). */
class OpenAiProviderDcsPromptContractTest {
    @Test void promptMapsDcsControlSignalsToRemoteControlButNotFeedbackOnly() throws Exception {
        String body = captureRequestBody();
        assertThat(body).contains("PHASE_071_DCS_REMOTE");
        assertThat(body).contains("Set remoteControl=true when the requirement says the motor is controlled or started/stopped by DCS or PLC");
        assertThat(body).contains("If DCS is mentioned only for run/fault/status feedback, do not set remoteControl to true from that alone.");
        assertThat(body).contains("PHASE_071_BOOLEAN_NULL");
        assertThat(body.indexOf("PHASE_071_DCS_REMOTE")).isGreaterThan(body.indexOf("PHASE_071_BOOLEAN_NULL"));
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
