package com.manulife.electrical.controller;

import com.manulife.electrical.model.DxfImportResult;
import com.manulife.electrical.model.SymbolMappingRequest;
import com.manulife.electrical.model.SymbolMappingResponse;
import com.manulife.electrical.service.DxfImportService;
import com.manulife.electrical.service.SymbolLibraryService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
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
        String name = resolveFileName(file);
        return dxfImportService.parse(name, file.getBytes());
    }

    @PostMapping(value = "/validate-symbol-mapping", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SymbolMappingResponse validateMapping(
            @RequestPart("file") MultipartFile file,
            @RequestParam("symbolId") String symbolId,
            @RequestParam("enterpriseBlockName") String enterpriseBlockName,
            @RequestParam(value = "sourceFile", required = false) String sourceFile) throws IOException {
        String actualFileName = resolveFileName(file);
        SymbolMappingRequest mapping = new SymbolMappingRequest(
                requireText(symbolId, "symbolId"),
                requireText(enterpriseBlockName, "enterpriseBlockName"),
                sourceFile == null || sourceFile.isBlank() ? actualFileName : sourceFile.trim()
        );
        DxfImportResult result = dxfImportService.parse(actualFileName, file.getBytes());
        return dxfImportService.validateMapping(mapping, result, symbolLibraryService);
    }

    private String resolveFileName(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("DXF文件不能为空。");
        String name = file.getOriginalFilename() == null ? "template.dxf" : file.getOriginalFilename();
        if (!name.toLowerCase().endsWith(".dxf")) throw new IllegalArgumentException("只允许上传.dxf文件。");
        return name;
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + "不能为空。");
        return value.trim();
    }
}
