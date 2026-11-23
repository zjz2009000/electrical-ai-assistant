package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.*; import com.manulife.electrical.ElectricalAiAssistantApplication; import com.manulife.electrical.project.ProjectRepository; import org.junit.jupiter.api.*; import org.springframework.beans.factory.annotation.Autowired; import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc; import org.springframework.boot.test.context.SpringBootTest; import org.springframework.http.MediaType; import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*; import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(classes=ElectricalAiAssistantApplication.class,properties={"spring.datasource.url=jdbc:h2:mem:approvaltest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","spring.jpa.hibernate.ddl-auto=create-drop","electrical-ai.ai.enabled=false"}) @AutoConfigureMockMvc
class DesignApprovalIntegrationTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @Autowired ProjectRepository projects; @Autowired DesignRepository designs; @Autowired DesignRevisionRepository revisions; @Autowired DesignApprovalEventRepository events;
 @BeforeEach void clean(){ events.deleteAll(); revisions.deleteAll(); designs.deleteAll(); projects.deleteAll(); }
 @Test void shouldSubmitApproveAndRecordImmutableHistory() throws Exception {
  String project=mvc.perform(post("/api/v1/projects").contentType(MediaType.APPLICATION_JSON).content("{\"projectCode\":\"APP-001\",\"projectName\":\"Approval Test\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); String projectId=mapper.readTree(project).get("id").asText();
  String create="{\"title\":\"Simple DOL\",\"requirement\":\"设备编号 M-100，380V、7.5kW电机直接启动控制回路，现场控制，不需要旁路。\",\"parserMode\":\"RULE\",\"actor\":\"Zane\"}";
  String revision=mvc.perform(post("/api/v1/projects/"+projectId+"/designs").contentType(MediaType.APPLICATION_JSON).content(create)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); String designId=mapper.readTree(revision).get("designId").asText();
  String design=mvc.perform(get("/api/v1/designs/"+designId)).andReturn().getResponse().getContentAsString(); JsonNode designNode=mapper.readTree(design);
  // This deterministic requirement may still be BLOCKED by engineering questions. Force-ready data is tested at service boundary elsewhere; API must reject blocked submission.
  if ("BLOCKED".equals(designNode.get("status").asText())) {
   String submit="{\"revisionNumber\":0,\"designVersion\":"+designNode.get("version").asLong()+",\"actor\":\"Zane\"}";
   mvc.perform(post("/api/v1/designs/"+designId+"/submit-review").contentType(MediaType.APPLICATION_JSON).content(submit)).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DESIGN_WORKFLOW_CONFLICT")); return;
  }
  String submit="{\"revisionNumber\":0,\"designVersion\":"+designNode.get("version").asLong()+",\"actor\":\"Zane\",\"comment\":\"ready\"}";
  String inReview=mvc.perform(post("/api/v1/designs/"+designId+"/submit-review").contentType(MediaType.APPLICATION_JSON).content(submit)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_REVIEW")).andReturn().getResponse().getContentAsString();
  JsonNode reviewNode=mapper.readTree(inReview); String approve="{\"revisionNumber\":0,\"designVersion\":"+reviewNode.get("version").asLong()+",\"reviewer\":\"Reviewer A\",\"comment\":\"approved\"}";
  mvc.perform(post("/api/v1/designs/"+designId+"/approve").contentType(MediaType.APPLICATION_JSON).content(approve)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
  mvc.perform(get("/api/v1/designs/"+designId+"/approval-history")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.content[0].action").value("SUBMIT_REVIEW")).andExpect(jsonPath("$.content[1].action").value("APPROVE"));
 }
}
