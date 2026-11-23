package com.manulife.electrical.design;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.service.DxfDrawingService;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/designs/{designId}")
public class DesignReleaseController {
    private final DesignReleaseService service;
    private final DxfDrawingService dxf;
    private final ObjectMapper objectMapper;

    public DesignReleaseController(DesignReleaseService service, DxfDrawingService dxf, ObjectMapper objectMapper) {
        this.service = service;
        this.dxf = dxf;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/releases")
    public Page<DesignReleaseResponse> releases(@PathVariable UUID designId, @RequestParam(defaultValue = "0") Integer page, @RequestParam(defaultValue = "20") Integer size) {
        return service.list(designId, page, size);
    }

    @GetMapping("/approved/snapshot")
    public ApprovedSnapshotResponse approved(@PathVariable UUID designId) {
        return service.approvedSnapshot(designId);
    }

    @GetMapping(value = "/approved/export.dxf", produces = "application/dxf")
    public ResponseEntity<byte[]> approvedDxf(@PathVariable UUID designId) {
        ApprovedSnapshotResponse approved = service.approvedSnapshot(designId);
        DrawingSpec drawingSpec = objectMapper.convertValue(approved.drawingSpec(), DrawingSpec.class);
        byte[] content = dxf.renderApproved(drawingSpec, approved.revision(), approved.approvedBy(), approved.approvedAt()).getBytes(StandardCharsets.US_ASCII);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/dxf"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(approved.fileName()).build());
        headers.setCacheControl(CacheControl.noStore());
        headers.setPragma("no-cache");

        return ResponseEntity.ok().headers(headers).body(content);
    }
}
