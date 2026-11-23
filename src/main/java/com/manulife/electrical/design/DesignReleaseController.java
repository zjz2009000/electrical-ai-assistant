package com.manulife.electrical.design;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/designs/{designId}")
public class DesignReleaseController {
    private final DesignReleaseService service; public DesignReleaseController(DesignReleaseService service){this.service=service;}
    @GetMapping("/releases") public Page<DesignReleaseResponse> releases(@PathVariable UUID designId,@RequestParam(defaultValue="0") Integer page,@RequestParam(defaultValue="20") Integer size){return service.list(designId,page,size);}
    @GetMapping("/approved/snapshot") public ApprovedSnapshotResponse approved(@PathVariable UUID designId){return service.approvedSnapshot(designId);}
}
