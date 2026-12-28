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
class IoListControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldGenerateIoListFromDrawingSpec() throws Exception {
        String request = """
                {
                  "drawingNumber": "F-901",
                  "loadTag": "F-901",
                  "remoteControl": true,
                  "runFeedback": true,
                  "faultFeedback": true
                }
                """;

        mvc.perform(post("/api/v1/io-list/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points.length()").value(4))
                .andExpect(jsonPath("$.points[0].tag").value("DO1"))
                .andExpect(jsonPath("$.points[0].signalType").value("DO"))
                .andExpect(jsonPath("$.points[2].tag").value("DI1"))
                .andExpect(jsonPath("$.points[3].tag").value("DI2"));
    }
}