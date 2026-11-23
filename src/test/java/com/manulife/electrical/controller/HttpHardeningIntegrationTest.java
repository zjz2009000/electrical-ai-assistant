package com.manulife.electrical.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.ElectricalAiAssistantApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class, properties = "electrical-ai.ai.enabled=false")
@AutoConfigureMockMvc
class HttpHardeningIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void missingStaticResourceShouldReturn404WithCorrelationId() throws Exception {
        mockMvc.perform(get("/missing-resource.js").header("X-Correlation-ID", "not-found-001"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Correlation-ID", "not-found-001"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.correlationId").value("not-found-001"));
    }

    @Test
    void faviconShouldReturn204WithoutErrorBody() throws Exception {
        mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("X-Correlation-ID"));
    }

    @Test
    void providerErrorShouldContainCorrelationId() throws Exception {
        var request = java.util.Map.of("requirement", "测试需求", "parserMode", "AI");
        mockMvc.perform(post("/api/v1/drawings/design-with-provider")
                        .header("X-Correlation-ID", "provider-error-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_PROVIDER_UNAVAILABLE"))
                .andExpect(jsonPath("$.correlationId").value("provider-error-001"));
    }
}
