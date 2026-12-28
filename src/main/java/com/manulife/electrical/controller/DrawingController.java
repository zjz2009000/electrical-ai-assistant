package com.manulife.electrical.controller;

import com.manulife.electrical.model.DesignResponse;
import com.manulife.electrical.service.CableScheduleCsvService;
import com.manulife.electrical.model.CableSchedule;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.IoList;
import com.manulife.electrical.model.RequirementRequest;
import com.manulife.electrical.model.Severity;
import com.manulife.electrical.model.SymbolDefinition;
import com.manulife.electrical.model.TemplateDefinition;
import com.manulife.electrical.model.ValidationIssue;
import com.manulife.electrical.service.DxfDrawingService;
import com.manulife.electrical.service.IoListService;
import com.manulife.electrical.service.CableScheduleService;
import com.manulife.electrical.service.IoListCsvService;
import com.manulife.electrical.service.PdfDrawingService;
import com.manulife.electrical.service.RequirementParserService;
import com.manulife.electrical.service.RuleValidationService;
import com.manulife.electrical.service.SvgDrawingService;
import com.manulife.electrical.service.SymbolLibraryService;
import com.manulife.electrical.service.TemplateLibraryService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class DrawingController {

    private final RequirementParserService parser;
    private final RuleValidationService validator;
    private final SvgDrawingService svg;
    private final DxfDrawingService dxf;
    private final PdfDrawingService pdf;
    private final IoListService ioList;
    private final CableScheduleService cableSchedule;
    private final CableScheduleCsvService cableScheduleCsv;
    private final IoListCsvService ioListCsv;
    private final SymbolLibraryService symbols;
    private final TemplateLibraryService templates;

    public DrawingController(RequirementParserService parser, RuleValidationService validator, SvgDrawingService svg,
                             DxfDrawingService dxf, PdfDrawingService pdf, IoListService ioList, CableScheduleService cableSchedule, CableScheduleCsvService cableScheduleCsv, IoListCsvService ioListCsv,
                             SymbolLibraryService symbols, TemplateLibraryService templates) {
        this.parser = parser;
        this.validator = validator;
        this.svg = svg;
        this.dxf = dxf;
        this.pdf = pdf;
        this.ioList = ioList;
        this.cableSchedule = cableSchedule;
        this.cableScheduleCsv = cableScheduleCsv;
        this.ioListCsv = ioListCsv;
        this.symbols = symbols;
        this.templates = templates;
    }

    @GetMapping("/symbols")
    public List<SymbolDefinition> symbols() {
        return symbols.findAll();
    }

    @GetMapping("/templates")
    public List<TemplateDefinition> templates() {
        return templates.findAll();
    }

    @PostMapping("/drawings/design")
    public DesignResponse design(@Valid @RequestBody RequirementRequest request) {
        DrawingSpec spec = parser.parse(request.requirement());
        List<ValidationIssue> issues = validator.validate(spec);
        Boolean valid = issues.stream().noneMatch(issue -> issue.severity() == Severity.BLOCKING && !"E007".equals(issue.code()));
        return new DesignResponse(spec, issues, valid);
    }

    @PostMapping("/drawings/validate")
    public List<ValidationIssue> validate(@RequestBody DrawingSpec spec) {
        return validator.validate(spec);
    }

    @PostMapping(value = "/drawings/preview.svg", produces = "image/svg+xml")
    public String preview(@RequestBody DrawingSpec spec) {
        return svg.render(spec);
    }

    @PostMapping(value = "/drawings/export.dxf", produces = "application/dxf")
    public ResponseEntity<byte[]> exportDxf(@RequestBody DrawingSpec spec) {
        byte[] content = dxf.render(spec).getBytes(StandardCharsets.US_ASCII);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/dxf"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(spec.drawingNumber() + ".dxf").build());
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @PostMapping(value = "/drawings/export.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportPdf(@RequestBody DrawingSpec spec) {
        byte[] content = pdf.render(spec);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(pdf.fileName(spec)).build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).contentLength(content.length).body(content);
    }

    @PostMapping(value = "/io-list/generate", produces = MediaType.APPLICATION_JSON_VALUE)
    public IoList generateIoList(@RequestBody DrawingSpec spec) {
        return ioList.generate(spec);
    }

    @PostMapping(value = "/io-list/export.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<byte[]> exportIoListCsv(@RequestBody DrawingSpec spec) {
        byte[] content = ioListCsv.render(ioList.generate(spec));
        String loadTag = safeFilePart(spec.loadTag(), "drawing");
        String revision = safeFilePart(spec.revision(), "P0");
        String fileName = loadTag + "-" + revision + "-IO-List.csv";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv;charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).contentLength(content.length).body(content);
    }

    private String safeFilePart(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        return value.replaceAll("[^A-Za-z0-9._-]", "_");
    }
    @PostMapping(value = "/cable-schedule/generate", produces = MediaType.APPLICATION_JSON_VALUE)
    public CableSchedule generateCableSchedule(@RequestBody DrawingSpec spec) {
        return cableSchedule.generate(spec);
    }
    @PostMapping(value = "/cable-schedule/export.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<byte[]> exportCableScheduleCsv(@RequestBody DrawingSpec spec) {
        byte[] content = cableScheduleCsv.render(cableSchedule.generate(spec));
        String fileName = safeFilePart(spec.loadTag(), "drawing") + "-" + safeFilePart(spec.revision(), "P0") + "-Cable-Schedule.csv";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv;charset=UTF-8"));
        headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
        headers.setCacheControl(CacheControl.noStore());
        return ResponseEntity.ok().headers(headers).contentLength(content.length).body(content);
    }}