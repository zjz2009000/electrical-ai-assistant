package com.manulife.electrical.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IoListCsvControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldExportRevisionAwareUtf8BomCsv() throws Exception {
        String request = """
                {
                  "drawingNumber": "F-901",
                  "revision": "P19",
                  "loadTag": "F-901",
                  "remoteControl": true,
                  "runFeedback": true,
                  "faultFeedback": true
                }
                """;

        byte[] body = mvc.perform(post("/api/v1/io-list/export.csv")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("F-901-P19-IO-List.csv")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(body).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
        String csv = new String(body, 3, body.length - 3, StandardCharsets.UTF_8);
        assertThat(csv).contains("Tag,Type,Description,Source,Destination");
        assertThat(csv).contains("\"DO1\",\"DO\",\"Remote Start Command\"");
        assertThat(csv).contains("\"DI1\",\"DI\",\"Running Feedback\"");
    }
}