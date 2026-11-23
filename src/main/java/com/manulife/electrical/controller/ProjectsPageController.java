package com.manulife.electrical.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProjectsPageController {

    @GetMapping("/projects")
    public String redirectToProjects() { return "redirect:/projects/"; }

    @GetMapping("/projects/")
    public String projectsIndex() { return "forward:/projects/index.html"; }
}
