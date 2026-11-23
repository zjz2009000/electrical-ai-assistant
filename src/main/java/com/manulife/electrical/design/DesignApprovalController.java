package com.manulife.electrical.design;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/designs/{designId}")
public class DesignApprovalController {
    private final DesignApprovalService service; public DesignApprovalController(DesignApprovalService service) { this.service = service; }
    @PostMapping("/submit-review") public DesignResponse submit(@PathVariable UUID designId, @Valid @RequestBody SubmitReviewRequest request) { return service.submit(designId, request); }
    @PostMapping("/approve") public DesignResponse approve(@PathVariable UUID designId, @Valid @RequestBody ReviewDecisionRequest request) { return service.approve(designId, request); }
    @PostMapping("/reject") public DesignResponse reject(@PathVariable UUID designId, @Valid @RequestBody ReviewDecisionRequest request) { return service.reject(designId, request); }
    @GetMapping("/approval-history") public Page<ApprovalEventResponse> history(@PathVariable UUID designId, @RequestParam(defaultValue="0") Integer page, @RequestParam(defaultValue="20") Integer size) { return service.history(designId, page, size); }
}
