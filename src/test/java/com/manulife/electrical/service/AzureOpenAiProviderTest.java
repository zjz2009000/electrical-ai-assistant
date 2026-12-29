package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.config.RequirementAiProperties;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.model.RequirementProviderType;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AzureOpenAiProviderTest {
    @Test
    void azureV1UsesApiKeyAndCorrectPathAndDeployment() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/openai/v1/chat/completions", exchange -> {
            requests.incrementAndGet();
            assertThat(exchange.getRequestHeaders().getFirst("api-key")).isEqualTo("local-test-key");
            assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isNull();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(body).contains("azure-test-deployment");
            byte[] bytes = "bad request".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(400, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
        });
        server.start();
        try {
            RequirementAiProperties properties = new RequirementAiProperties();
            properties.setEnabled(true);
            properties.setProvider("OPENAI_COMPATIBLE"); // Local HTTP mock, Azure HTTPS validation tested separately.
            properties.setAuthType("API_KEY");
            properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/openai/v1");
            properties.setApiKey("local-test-key");
            properties.setModel("azure-test-deployment");
            var provider = new OpenAiCompatibleRequirementProvider(properties, new RequirementSpecValidator(), new ObjectMapper());
            assertThatThrownBy(() -> provider.parse("test requirement")).isInstanceOf(RequirementProviderException.class).hasMessageContaining("HTTP 400");
            assertThat(requests.get()).isEqualTo(1);
        } finally { server.stop(0); }
    }

    @Test
    void azureRequiresHttpsAndApiKeyAuth() {
        RequirementAiProperties properties = new RequirementAiProperties();
        properties.setProvider("AZURE_OPENAI");
        properties.setAuthType("BEARER");
        properties.setBaseUrl("https://example.openai.azure.com/openai/v1");
        assertThatThrownBy(properties::validateProviderConfiguration).isInstanceOf(IllegalArgumentException.class);
        properties.setAuthType("API_KEY");
        properties.setBaseUrl("http://example.openai.azure.com/openai/v1");
        assertThatThrownBy(properties::validateProviderConfiguration).isInstanceOf(IllegalArgumentException.class);
        properties.setBaseUrl("https://example.openai.azure.com/openai/v1");
        properties.validateProviderConfiguration();
    }
}