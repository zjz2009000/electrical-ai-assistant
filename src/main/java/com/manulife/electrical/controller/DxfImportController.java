package com.manulife.electrical.controller;

import com.manulife.electrical.model.DxfImportResult;
import com.manulife.electrical.model.SymbolMappingRequest;
import com.manulife.electrical.model.SymbolMappingResponse;
import com.manulife.electrical.service.DxfImportService;
import com.manulife.electrical.service.SymbolLibraryService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/cad-templates")
public class DxfImportController {

    private final DxfImportService dxfImportService;
    private final SymbolLibraryService symbolLibraryService;

    public DxfImportController(DxfImportService dxfImportService, SymbolLibraryService symbolLibraryService) {
        this.dxfImportService = dxfImportService;
        this.symbolLibraryService = symbolLibraryService;
    }

    @PostMapping(value = "/import-dxf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DxfImportResult importDxf(@RequestPart("file") MultipartFile file) throws IOException {
        String name = file.getOriginalFilename() == null ? "template.dxf" : file.getOriginalFilename();
        if (!name.toLowerCase().endsWith(".dxf")) throw new IllegalArgumentException("只允许上传.dxf文件。" );
        return dxfImportService.parse(name, file.getBytes());
    }

    @PostMapping(value = "/validate-symbol-mapping", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SymbolMappingResponse validateMapping(@RequestPart("file") MultipartFile file, @Valid @RequestPart("mapping") SymbolMappingRequest mapping) throws IOException {
        DxfImportResult result = dxfImportService.parse(file.getOriginalFilename(), file.getBytes());
        return dxfImportService.validateMapping(mapping, result, symbolLibraryService);
    }
}
