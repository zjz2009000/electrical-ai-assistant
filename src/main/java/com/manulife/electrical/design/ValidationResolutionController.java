package com.manulife.electrical.design;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/designs/{designId}")
public class ValidationResolutionController {
    private final ValidationResolutionService service; public ValidationResolutionController(ValidationResolutionService service){this.service=service;}
    @PostMapping("/resolve-issues") @ResponseStatus(HttpStatus.CREATED) public RevisionResponse resolve(@PathVariable UUID designId,@Valid @RequestBody ResolveIssuesRequest request){return service.resolve(designId,request);}
    @GetMapping("/revisions/{revisionNumber}/resolutions") public List<ValidationResolutionResponse> list(@PathVariable UUID designId,@PathVariable Integer revisionNumber){return service.list(designId,revisionNumber);}
}
