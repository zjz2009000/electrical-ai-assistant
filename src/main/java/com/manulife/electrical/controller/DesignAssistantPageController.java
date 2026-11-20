package com.manulife.electrical.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DesignAssistantPageController {

    @GetMapping("/design-assistant")
    public String redirectToAssistant() {
        return "redirect:/design-assistant/";
    }

    @GetMapping("/design-assistant/")
    public String assistantIndex() {
        return "forward:/design-assistant/index.html";
    }
}
