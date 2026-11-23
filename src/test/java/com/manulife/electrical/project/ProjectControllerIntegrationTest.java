package com.manulife.electrical.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.ElectricalAiAssistantApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ElectricalAiAssistantApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:projecttest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ProjectControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ProjectRepository repository;

    @BeforeEach
    void clean() { repository.deleteAll(); }

    @Test
    void shouldCreateListUpdateArchiveAndRejectConflicts() throws Exception {
        String create = "{\"projectCode\":\"hk-001\",\"projectName\":\"Hong Kong Pump Upgrade\",\"location\":\"Hong Kong\",\"voltageStandardV\":380}";
        String response = mockMvc.perform(post("/api/v1/projects").contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.projectCode").value("HK-001")).andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(response);
        String id = created.get("id").asText();
        Long version = created.get("version").asLong();

        mockMvc.perform(post("/api/v1/projects").contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROJECT_CODE_CONFLICT"));
        mockMvc.perform(get("/api/v1/projects?size=500"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.size").value(100)).andExpect(jsonPath("$.totalElements").value(1));

        String update = "{\"projectName\":\"HK Pump Upgrade P1\",\"location\":\"Kowloon\",\"voltageStandardV\":400,\"version\":" + version + "}";
        String updated = mockMvc.perform(put("/api/v1/projects/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk()).andExpect(jsonPath("$.projectName").value("HK Pump Upgrade P1")).andReturn().getResponse().getContentAsString();
        Long newVersion = objectMapper.readTree(updated).get("version").asLong();

        mockMvc.perform(put("/api/v1/projects/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROJECT_VERSION_CONFLICT"));
        mockMvc.perform(delete("/api/v1/projects/" + id + "?version=" + newVersion))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ARCHIVED"));
        mockMvc.perform(get("/api/v1/projects/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PROJECT_NOT_FOUND"));
    }
}
