package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderSensitiveDataTest {

    private HttpServer server;

    @AfterEach
    void tearDown() { if (server != null) server.stop(0); }

    @Test
    void exceptionMustNotExposeApiKeyOrProviderBody() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            String body = "{\"error\":\"sensitive-provider-debug-body\"}";
            byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setApiKey("super-sensitive-test-key");
        properties.setModel("test-model");
        properties.setConnectTimeout(Duration.ofSeconds(1));
        properties.setReadTimeout(Duration.ofSeconds(1));
        var provider = new OpenAiCompatibleRequirementProvider(properties, new RequirementSpecValidator(), new ObjectMapper());

        assertThatThrownBy(() -> provider.parse("confidential motor requirement"))
                .isInstanceOf(RequirementProviderException.class)
                .hasMessageNotContaining("super-sensitive-test-key")
                .hasMessageNotContaining("sensitive-provider-debug-body")
                .hasMessageNotContaining("confidential motor requirement");
    }
}
