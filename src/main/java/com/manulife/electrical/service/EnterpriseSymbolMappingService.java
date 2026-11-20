package com.manulife.electrical.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.model.EnterpriseSymbolMapping;
import com.manulife.electrical.model.SymbolDefinition;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EnterpriseSymbolMappingService {

    private static final ZoneId HONG_KONG_ZONE = ZoneId.of("Asia/Hong_Kong");
    private final ObjectMapper objectMapper;
    private final SymbolLibraryService symbolLibraryService;
    private final Path storagePath;
    private final Map<String, EnterpriseSymbolMapping> mappings = new LinkedHashMap<>();

    public EnterpriseSymbolMappingService(
            ObjectMapper objectMapper,
            SymbolLibraryService symbolLibraryService,
            @Value("${electrical-ai.symbol-mapping-file:data/symbol-mappings.json}") String storageFile) {
        this.objectMapper = objectMapper;
        this.symbolLibraryService = symbolLibraryService;
        this.storagePath = Path.of(storageFile).toAbsolutePath().normalize();
    }

    @PostConstruct
    public synchronized void load() throws IOException {
        mappings.clear();
        if (!Files.exists(storagePath)) return;
        List<EnterpriseSymbolMapping> stored = objectMapper.readValue(storagePath.toFile(), new TypeReference<>() {});
        for (EnterpriseSymbolMapping mapping : stored) mappings.put(mapping.symbolId(), mapping);
    }

    public synchronized EnterpriseSymbolMapping save(String symbolId, String enterpriseBlockName, String sourceFile) throws IOException {
        SymbolDefinition symbol = symbolLibraryService.get(requireText(symbolId, "symbolId"));
        String blockName = requireText(enterpriseBlockName, "enterpriseBlockName");
        String file = requireText(sourceFile, "sourceFile");
        EnterpriseSymbolMapping mapping = new EnterpriseSymbolMapping(
                symbol.id(), blockName, file, symbol.attributeNames(), OffsetDateTime.now(HONG_KONG_ZONE));
        mappings.put(symbol.id(), mapping);
        persist();
        return mapping;
    }

    public synchronized List<EnterpriseSymbolMapping> findAll() {
        return mappings.values().stream().sorted(Comparator.comparing(EnterpriseSymbolMapping::symbolId)).toList();
    }

    public synchronized EnterpriseSymbolMapping get(String symbolId) {
        EnterpriseSymbolMapping mapping = mappings.get(symbolId);
        if (mapping == null) throw new IllegalArgumentException("企业符号映射不存在：" + symbolId);
        return mapping;
    }

    public synchronized void delete(String symbolId) throws IOException {
        if (mappings.remove(symbolId) == null) throw new IllegalArgumentException("企业符号映射不存在：" + symbolId);
        persist();
    }

    public synchronized String resolveBlockName(String symbolId, String defaultBlockName) {
        EnterpriseSymbolMapping mapping = mappings.get(symbolId);
        return mapping == null ? defaultBlockName : mapping.enterpriseBlockName();
    }

    private void persist() throws IOException {
        Path parent = storagePath.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), new ArrayList<>(findAll()));
        try {
            Files.move(temporary, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            Files.move(temporary, storagePath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + "不能为空。");
        return value.trim();
    }
}
