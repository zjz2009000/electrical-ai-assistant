package com.manulife.electrical.controller;

import com.manulife.electrical.ElectricalAiAssistantApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class)
@AutoConfigureMockMvc
class DesignAssistantStaticResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void assistantPathShouldRedirectToTrailingSlash() throws Exception {
        mockMvc.perform(get("/design-assistant"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/design-assistant/"));
    }

    @Test
    void assistantPathShouldForwardToIndex() throws Exception {
        mockMvc.perform(get("/design-assistant/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/design-assistant/index.html"));
    }

    @Test
    void assistantResourcesShouldBeServed() throws Exception {
        mockMvc.perform(get("/design-assistant/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Electrical AI Assistant")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"requirement\"")));
        mockMvc.perform(get("/design-assistant/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("generateDesign")));
    }
}
