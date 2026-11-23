package com.manulife.electrical.design;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
public class DesignController {
    private final DesignPersistenceService service; public DesignController(DesignPersistenceService service) { this.service = service; }
    @PostMapping("/api/v1/projects/{projectId}/designs") @ResponseStatus(HttpStatus.CREATED) public RevisionResponse createDesign(@PathVariable UUID projectId, @Valid @RequestBody CreateDesignRequest request) { return service.createDesign(projectId, request); }
    @GetMapping("/api/v1/projects/{projectId}/designs") public Page<DesignResponse> listDesigns(@PathVariable UUID projectId, @RequestParam(defaultValue="0") Integer page, @RequestParam(defaultValue="20") Integer size) { return service.listDesigns(projectId, page, size); }
    @GetMapping("/api/v1/designs/{designId}") public DesignResponse getDesign(@PathVariable UUID designId) { return service.getDesign(designId); }
    @PostMapping("/api/v1/designs/{designId}/revisions") @ResponseStatus(HttpStatus.CREATED) public RevisionResponse createRevision(@PathVariable UUID designId, @Valid @RequestBody CreateRevisionRequest request) { return service.createRevision(designId, request); }
    @GetMapping("/api/v1/designs/{designId}/revisions") public Page<RevisionResponse> revisions(@PathVariable UUID designId, @RequestParam(defaultValue="0") Integer page, @RequestParam(defaultValue="20") Integer size) { return service.listRevisions(designId, page, size); }
    @GetMapping("/api/v1/designs/{designId}/revisions/{revisionNumber}") public RevisionResponse revision(@PathVariable UUID designId, @PathVariable Integer revisionNumber) { return service.getRevision(designId, revisionNumber); }
}
