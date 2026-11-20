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
class CadManagerStaticResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managerPathShouldRedirectToTrailingSlash() throws Exception {
        mockMvc.perform(get("/cad-manager"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", "/cad-manager/"));
    }

    @Test
    void managerPathWithTrailingSlashShouldForwardToIndex() throws Exception {
        mockMvc.perform(get("/cad-manager/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/cad-manager/index.html"));
    }

    @Test
    void managerIndexShouldContainStableAsciiMarker() throws Exception {
        mockMvc.perform(get("/cad-manager/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Electrical AI Assistant")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"dxfFile\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"mappingRows\"")));
    }

    @Test
    void managerJavascriptShouldBeServed() throws Exception {
        mockMvc.perform(get("/cad-manager/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/javascript"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("analyzeFile")));
    }
}
