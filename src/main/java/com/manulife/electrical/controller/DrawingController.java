package com.manulife.electrical.controller;

import com.manulife.electrical.model.*;
import com.manulife.electrical.service.*;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/drawings")
public class DrawingController {
    private final RequirementParserService parser;
    private final RuleValidationService validator;
    private final SvgDrawingService svg;
    private final DxfDrawingService dxf;

    public DrawingController(RequirementParserService parser, RuleValidationService validator, SvgDrawingService svg, DxfDrawingService dxf) {
        this.parser = parser;
        this.validator = validator;
        this.svg = svg;
        this.dxf = dxf;
    }

    @PostMapping("/design")
    public DesignResponse design(@Valid @RequestBody RequirementRequest request) {
        DrawingSpec spec = parser.parse(request.requirement());
        List<ValidationIssue> issues = validator.validate(spec);
        boolean renderable = issues.stream().noneMatch(i -> i.severity() == Severity.BLOCKING && !"E007".equals(i.code()));
        return new DesignResponse(spec, issues, renderable);
    }

    @PostMapping("/validate")
    public List<ValidationIssue> validate(@RequestBody DrawingSpec spec) { return validator.validate(spec); }

    @PostMapping(value = "/preview.svg", produces = "image/svg+xml")
    public String preview(@RequestBody DrawingSpec spec) { return svg.render(spec); }

    @PostMapping(value = "/export.dxf", produces = "application/dxf")
    public ResponseEntity<byte[]> export(@RequestBody DrawingSpec spec) {
        byte[] content = dxf.render(spec).getBytes(StandardCharsets.US_ASCII);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/dxf"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(spec.drawingNumber() + ".dxf").build());
        return ResponseEntity.ok().headers(headers).body(content);
    }
}
