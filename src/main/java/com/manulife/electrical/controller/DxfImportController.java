package com.manulife.electrical.controller;

import com.manulife.electrical.model.*;
import com.manulife.electrical.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/cad-templates")
public class DxfImportController {

    private final DxfImportService dxfImportService;
    private final SymbolLibraryService symbolLibraryService;
    private final EnterpriseSymbolMappingService mappingService;
    private final EnterpriseBlockAssetService blockAssetService;

    public DxfImportController(DxfImportService dxfImportService, SymbolLibraryService symbolLibraryService,
            EnterpriseSymbolMappingService mappingService, EnterpriseBlockAssetService blockAssetService) {
        this.dxfImportService = dxfImportService; this.symbolLibraryService = symbolLibraryService;
        this.mappingService = mappingService; this.blockAssetService = blockAssetService;
    }

    @PostMapping(value = "/import-dxf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DxfImportResult importDxf(@RequestPart("file") MultipartFile file) throws IOException { String name = resolveFileName(file); return dxfImportService.parse(name, file.getBytes()); }

    @PostMapping(value = "/validate-symbol-mapping", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SymbolMappingResponse validateMapping(@RequestPart("file") MultipartFile file, @RequestParam("symbolId") String symbolId,
            @RequestParam("enterpriseBlockName") String enterpriseBlockName, @RequestParam(value = "sourceFile", required = false) String sourceFile) throws IOException {
        String actualFileName = resolveFileName(file); SymbolMappingRequest mapping = mapping(symbolId, enterpriseBlockName, sourceFile, actualFileName);
        return dxfImportService.validateMapping(mapping, dxfImportService.parse(actualFileName, file.getBytes()), symbolLibraryService);
    }

    @PostMapping(value = "/symbol-mappings", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EnterpriseSymbolMapping validateAndSaveMapping(@RequestPart("file") MultipartFile file, @RequestParam("symbolId") String symbolId,
            @RequestParam("enterpriseBlockName") String enterpriseBlockName, @RequestParam(value = "sourceFile", required = false) String sourceFile) throws IOException {
        String actualFileName = resolveFileName(file); SymbolMappingRequest request = mapping(symbolId, enterpriseBlockName, sourceFile, actualFileName);
        DxfImportResult result = dxfImportService.parse(actualFileName, file.getBytes());
        SymbolMappingResponse validation = dxfImportService.validateMapping(request, result, symbolLibraryService);
        if (!Boolean.TRUE.equals(validation.compatible())) throw new IllegalArgumentException(String.join("; ", validation.issues()));
        EnterpriseSymbolMapping saved = mappingService.save(request.symbolId(), request.enterpriseBlockName(), request.sourceFile());
        blockAssetService.save(request.symbolId(), request.enterpriseBlockName(), request.sourceFile(), result);
        return saved;
    }

    @GetMapping("/symbol-mappings") public List<EnterpriseSymbolMapping> mappings() { return mappingService.findAll(); }
    @GetMapping("/symbol-mappings/{symbolId}") public EnterpriseSymbolMapping mapping(@PathVariable String symbolId) { return mappingService.get(symbolId); }
    @GetMapping("/block-assets") public List<EnterpriseBlockAsset> assets() { return blockAssetService.findAll(); }

    @DeleteMapping("/symbol-mappings/{symbolId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMapping(@PathVariable String symbolId) throws IOException { mappingService.delete(symbolId); blockAssetService.delete(symbolId); }

    private SymbolMappingRequest mapping(String symbolId, String enterpriseBlockName, String sourceFile, String actualFileName) {
        return new SymbolMappingRequest(requireText(symbolId, "symbolId"), requireText(enterpriseBlockName, "enterpriseBlockName"), sourceFile == null || sourceFile.isBlank() ? actualFileName : sourceFile.trim());
    }
    private String resolveFileName(MultipartFile file) { if (file == null || file.isEmpty()) throw new IllegalArgumentException("DXF文件不能为空。"); String name = file.getOriginalFilename() == null ? "template.dxf" : file.getOriginalFilename(); if (!name.toLowerCase().endsWith(".dxf")) throw new IllegalArgumentException("只允许上传.dxf文件。"); return name; }
    private String requireText(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + "不能为空。"); return value.trim(); }
}
