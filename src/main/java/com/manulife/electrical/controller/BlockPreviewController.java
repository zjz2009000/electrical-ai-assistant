package com.manulife.electrical.controller;

import com.manulife.electrical.model.BlockAssetDiagnostics;
import com.manulife.electrical.service.EnterpriseBlockPreviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cad-templates/block-assets")
public class BlockPreviewController {

    private final EnterpriseBlockPreviewService previewService;

    public BlockPreviewController(EnterpriseBlockPreviewService previewService) {
        this.previewService = previewService;
    }

    @GetMapping(value = "/{symbolId}/preview.svg", produces = "image/svg+xml")
    public String preview(@PathVariable String symbolId) {
        return previewService.render(symbolId);
    }

    @GetMapping("/{symbolId}/diagnostics")
    public BlockAssetDiagnostics diagnostics(@PathVariable String symbolId) {
        return previewService.diagnostics(symbolId);
    }
}
