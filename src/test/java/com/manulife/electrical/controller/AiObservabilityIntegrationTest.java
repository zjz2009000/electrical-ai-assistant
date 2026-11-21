package com.manulife.electrical.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.ElectricalAiAssistantApplication;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class, properties = "electrical-ai.ai.enabled=false")
@AutoConfigureMockMvc
class AiObservabilityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MeterRegistry meterRegistry;

    @Test
    void shouldExposeSafeStatusCorrelationIdAndMetrics() throws Exception {
        mockMvc.perform(get("/api/v1/ai/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.configured").value(false))
                .andExpect(jsonPath("$.apiKey").doesNotExist());

        var body = java.util.Map.of("requirement", "设备编号 F-801，380V、22kW风机变频控制，现场控制，不需要旁路。", "parserMode", "RULE");
        mockMvc.perform(post("/api/v1/drawings/design-with-provider")
                        .header("X-Correlation-ID", "test-correlation-801")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", "test-correlation-801"));

        assertThat(meterRegistry.find("electrical.ai.design.requests").tag("mode", "RULE").tag("outcome", "success").counter()).isNotNull();
    }
}
