package com.manulife.electrical.controller;

import com.manulife.electrical.model.AiProviderStatus;
import com.manulife.electrical.service.AiProviderStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiDiagnosticsController {

    private final AiProviderStatusService statusService;

    public AiDiagnosticsController(AiProviderStatusService statusService) { this.statusService = statusService; }

    @GetMapping("/status")
    public AiProviderStatus status() { return statusService.status(); }
}
