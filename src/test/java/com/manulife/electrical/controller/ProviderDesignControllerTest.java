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
class ProviderDesignControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void autoModeShouldReturnRuleMetadataAndDrawing() throws Exception {
        var body = java.util.Map.of(
                "requirement", "设备编号 F-701，380V、22kW风机变频控制，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA。",
                "parserMode", "AUTO");
        mockMvc.perform(post("/api/v1/drawings/design-with-provider")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parserMetadata.provider").value("RULE_BASED"))
                .andExpect(jsonPath("$.parserMetadata.fallbackUsed").value(false))
                .andExpect(jsonPath("$.requirementSpec.loadTag").value("F-701"))
                .andExpect(jsonPath("$.spec.loadTag").value("F-701"))
                .andExpect(jsonPath("$.spec.bypassRequired").value(false));
    }

    @Test
    void forcedAiModeShouldReturnServiceUnavailableWhenDisabled() throws Exception {
        var body = java.util.Map.of("requirement", "测试需求", "parserMode", "AI");
        mockMvc.perform(post("/api/v1/drawings/design-with-provider")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("AI_PROVIDER_UNAVAILABLE"));
    }
}
