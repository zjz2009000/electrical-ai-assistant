package com.manulife.electrical.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CableScheduleControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldGenerateDigitalAndShieldedAnalogCables() throws Exception {
        String request = """
                {
                  "drawingNumber": "F-901",
                  "revision": "P19",
                  "loadTag": "F-901",
                  "remoteControl": true,
                  "startingMethod": "VFD"
                }
                """;

        mvc.perform(post("/api/v1/cable-schedule/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cables.length()").value(4))
                .andExpect(jsonPath("$.cables[0].cableTag").value("CBL-F901-001"))
                .andExpect(jsonPath("$.cables[0].shielded").value(false))
                .andExpect(jsonPath("$.cables[2].signalType").value("AO"))
                .andExpect(jsonPath("$.cables[2].shielded").value(true))
                .andExpect(jsonPath("$.cables[2].shieldGrounding").value("DCS/control-panel side single-point grounding; field side insulated"));
    }
}