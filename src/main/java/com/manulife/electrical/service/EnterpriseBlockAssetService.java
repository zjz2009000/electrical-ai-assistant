package com.manulife.electrical.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manulife.electrical.model.DxfBlockDefinition;
import com.manulife.electrical.model.DxfImportResult;
import com.manulife.electrical.model.DxfLayerDefinition;
import com.manulife.electrical.model.EnterpriseBlockAsset;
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
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class EnterpriseBlockAssetService {

    private static final ZoneId HONG_KONG_ZONE = ZoneId.of("Asia/Hong_Kong");
    private final ObjectMapper objectMapper;
    private final Path storagePath;
    private final Map<String, EnterpriseBlockAsset> assets = new LinkedHashMap<>();

    public EnterpriseBlockAssetService(ObjectMapper objectMapper,
            @Value("${electrical-ai.block-asset-file:data/block-assets.json}") String storageFile) {
        this.objectMapper = objectMapper;
        this.storagePath = Path.of(storageFile).toAbsolutePath().normalize();
    }

    @PostConstruct
    public synchronized void load() throws IOException {
        assets.clear();
        if (!Files.exists(storagePath)) return;
        List<EnterpriseBlockAsset> stored = objectMapper.readValue(storagePath.toFile(), new TypeReference<>() {});
        for (EnterpriseBlockAsset asset : stored) assets.put(asset.symbolId(), asset);
    }

    public synchronized EnterpriseBlockAsset save(String symbolId, String blockName, String sourceFile, DxfImportResult result) throws IOException {
        DxfBlockDefinition block = result.blocks().stream().filter(value -> value.name().equalsIgnoreCase(blockName)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("DXF中不存在块：" + blockName));
        Set<String> usedLayers = block.layers().stream().collect(Collectors.toSet());
        List<DxfLayerDefinition> layers = result.layers().stream().filter(layer -> usedLayers.contains(layer.name())).toList();
        EnterpriseBlockAsset asset = new EnterpriseBlockAsset(symbolId, block.name(), sourceFile, block.baseX(), block.baseY(),
                block.entities(), block.attributes(), layers, OffsetDateTime.now(HONG_KONG_ZONE));
        assets.put(symbolId, asset);
        persist();
        return asset;
    }

    public synchronized EnterpriseBlockAsset find(String symbolId) {
        return assets.get(symbolId);
    }

    public synchronized List<EnterpriseBlockAsset> findAll() {
        return assets.values().stream().sorted(Comparator.comparing(EnterpriseBlockAsset::symbolId)).toList();
    }

    public synchronized void delete(String symbolId) throws IOException {
        assets.remove(symbolId);
        persist();
    }

    private void persist() throws IOException {
        Path parent = storagePath.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), new ArrayList<>(findAll()));
        try { Files.move(temporary, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (IOException ex) { Files.move(temporary, storagePath, StandardCopyOption.REPLACE_EXISTING); }
    }
}
