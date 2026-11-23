package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.*; import com.manulife.electrical.ElectricalAiAssistantApplication; import com.manulife.electrical.project.ProjectRepository; import org.junit.jupiter.api.*; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.http.MediaType; import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat; import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(classes=ElectricalAiAssistantApplication.class, properties={"spring.datasource.url=jdbc:h2:mem:revisiontest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","electrical-ai.ai.enabled=false"}) @AutoConfigureMockMvc
class DesignRevisionIntegrationTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @Autowired ProjectRepository projects; @Autowired DesignRepository designs; @Autowired DesignRevisionRepository revisions;
 @BeforeEach void clean(){ revisions.deleteAll(); designs.deleteAll(); projects.deleteAll(); }
 @Test void shouldCreateImmutableP0P1AndRejectArchivedProject() throws Exception {
  String project=mvc.perform(post("/api/v1/projects").contentType(MediaType.APPLICATION_JSON).content("{\"projectCode\":\"REV-001\",\"projectName\":\"Revision Test\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); String projectId=mapper.readTree(project).get("id").asText();
  String create="{\"title\":\"Fan Control\",\"requirement\":\"设备编号 F-901，380V、22kW风机变频控制，现场控制，不需要旁路，频率给定采用4-20mA。\",\"parserMode\":\"RULE\",\"actor\":\"Zane\"}";
  String p0=mvc.perform(post("/api/v1/projects/"+projectId+"/designs").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated()).andExpect(jsonPath("$.revision").value("P0")).andReturn().getResponse().getContentAsString(); JsonNode p0Node=mapper.readTree(p0); String designId=p0Node.get("designId").asText(); String p0Hash=p0Node.get("snapshotSha256").asText(); assertThat(p0Hash).hasSize(64);
  String p1="{\"requirement\":\"设备编号 F-901，380V、30kW风机变频控制，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA。\",\"parserMode\":\"RULE\",\"actor\":\"Zane\"}";
  mvc.perform(post("/api/v1/designs/"+designId+"/revisions").contentType(MediaType.APPLICATION_JSON).content(p1)).andExpect(status().isCreated()).andExpect(jsonPath("$.revision").value("P1")).andExpect(jsonPath("$.snapshotSha256").value(org.hamcrest.Matchers.not(p0Hash)));
  mvc.perform(get("/api/v1/designs/"+designId+"/revisions/0")).andExpect(status().isOk()).andExpect(jsonPath("$.revision").value("P0")).andExpect(jsonPath("$.drawingSpec.ratedPowerKw").value(22.0));
  mvc.perform(get("/api/v1/designs/"+designId+"/revisions/1")).andExpect(status().isOk()).andExpect(jsonPath("$.drawingSpec.ratedPowerKw").value(30.0));
  mvc.perform(get("/api/v1/designs/"+designId+"/revisions")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
  String current=mvc.perform(get("/api/v1/projects/"+projectId)).andReturn().getResponse().getContentAsString(); long version=mapper.readTree(current).get("version").asLong(); mvc.perform(delete("/api/v1/projects/"+projectId+"?version="+version)).andExpect(status().isOk());
  mvc.perform(post("/api/v1/designs/"+designId+"/revisions").contentType(MediaType.APPLICATION_JSON).content(p1)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROJECT_ARCHIVED"));
 }
}
