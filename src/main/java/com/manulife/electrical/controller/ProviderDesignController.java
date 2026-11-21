package com.manulife.electrical.controller;

import com.manulife.electrical.model.ProviderDesignRequest;
import com.manulife.electrical.model.ProviderDesignResponse;
import com.manulife.electrical.model.RequirementParserMode;
import com.manulife.electrical.service.DesignRequestObservabilityService;
import com.manulife.electrical.service.ProviderDesignService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/drawings")
public class ProviderDesignController {

    private final ProviderDesignService providerDesignService;
    private final DesignRequestObservabilityService observabilityService;

    public ProviderDesignController(ProviderDesignService providerDesignService, DesignRequestObservabilityService observabilityService) {
        this.providerDesignService = providerDesignService;
        this.observabilityService = observabilityService;
    }

    @PostMapping("/design-with-provider")
    public ProviderDesignResponse design(@Valid @RequestBody ProviderDesignRequest request) {
        RequirementParserMode mode = request.parserMode() == null ? RequirementParserMode.AUTO : request.parserMode();
        long start = System.nanoTime();
        try {
            ProviderDesignResponse response = providerDesignService.design(request);
            observabilityService.success(mode, response.parserMetadata(), System.nanoTime() - start);
            return response;
        } catch (RuntimeException ex) {
            observabilityService.failure(mode, ex, System.nanoTime() - start);
            throw ex;
        }
    }
}
