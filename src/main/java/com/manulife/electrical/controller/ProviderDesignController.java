package com.manulife.electrical.controller;

import com.manulife.electrical.model.ProviderDesignRequest;
import com.manulife.electrical.model.ProviderDesignResponse;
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

    public ProviderDesignController(ProviderDesignService providerDesignService) {
        this.providerDesignService = providerDesignService;
    }

    @PostMapping("/design-with-provider")
    public ProviderDesignResponse design(@Valid @RequestBody ProviderDesignRequest request) {
        return providerDesignService.design(request);
    }
}
