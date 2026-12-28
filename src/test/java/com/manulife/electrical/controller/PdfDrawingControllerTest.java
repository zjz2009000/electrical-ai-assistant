package com.manulife.electrical.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.ElectricalAiAssistantApplication;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.service.RequirementParserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class, properties = "electrical-ai.ai.enabled=false")
@AutoConfigureMockMvc
class PdfDrawingControllerTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void shouldDownloadPdfWithRevisionAwareFileName() throws Exception {
        DrawingSpec spec = new RequirementParserService().parse("F-901 380V 22kW VFD motor, local and DCS remote control, no bypass, 4-20mA speed reference.");
        byte[] body = mvc.perform(post("/api/v1/drawings/export.pdf").contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_PDF).content(mapper.writeValueAsBytes(spec)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + spec.drawingNumber() + "-" + spec.revision() + ".pdf\""))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(body).startsWith((byte)'%', (byte)'P', (byte)'D', (byte)'F', (byte)'-');
    }
}