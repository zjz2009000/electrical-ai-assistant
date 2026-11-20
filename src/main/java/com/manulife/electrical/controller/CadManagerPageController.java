package com.manulife.electrical.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CadManagerPageController {

    @GetMapping("/cad-manager")
    public String redirectToManager() {
        return "redirect:/cad-manager/";
    }

    @GetMapping("/cad-manager/")
    public String managerIndex() {
        return "forward:/cad-manager/index.html";
    }
}
