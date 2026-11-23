package com.manulife.electrical.controller;

import com.manulife.electrical.ElectricalAiAssistantApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=ElectricalAiAssistantApplication.class,properties="spring.datasource.url=jdbc:h2:mem:projectspage;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ProjectsStaticResourceTest {
 @Autowired MockMvc mvc;
 @Test void projectsPageAndResourcesShouldBeServed() throws Exception {
  mvc.perform(get("/projects")).andExpect(status().is3xxRedirection()).andExpect(header().string("Location","/projects/"));
  mvc.perform(get("/projects/")).andExpect(status().isOk()).andExpect(forwardedUrl("/projects/index.html"));
  mvc.perform(get("/projects/index.html")).andExpect(status().isOk()).andExpect(content().string(containsString("id=\"projectStatus\""))).andExpect(content().string(containsString("v0.6.0-phase3")));
  mvc.perform(get("/projects/app.js")).andExpect(status().isOk()).andExpect(content().string(containsString("/api/v1/projects"))).andExpect(content().string(containsString("/api/v1/drawings/preview.svg"))).andExpect(content().string(containsString("phase3-dialog-cancel-hotfix")));
 }
}
