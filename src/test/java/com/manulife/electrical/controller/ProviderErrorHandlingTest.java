package com.manulife.electrical.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.ElectricalAiAssistantApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class, properties = "electrical-ai.ai.enabled=false")
@AutoConfigureMockMvc
class ProviderErrorHandlingTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void forcedAiModeShouldReturnServiceUnavailableWhenNotConfigured() throws Exception {
        var request = java.util.Map.of("requirement", "测试需求", "parserMode", "AI");
        mockMvc.perform(post("/api/v1/drawings/design-with-provider")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_PROVIDER_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("AI Provider未启用或配置不完整。"));
    }
}
