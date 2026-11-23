package com.manulife.electrical.design;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class DesignSnapshotService {
    private final ObjectMapper mapper;
    public DesignSnapshotService(ObjectMapper objectMapper) { this.mapper = objectMapper.copy().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS); }
    public String json(Object value) { try { return mapper.writeValueAsString(value); } catch (JsonProcessingException ex) { throw new IllegalStateException("无法序列化设计快照。", ex); } }
    public JsonNode tree(String json) { try { return mapper.readTree(json); } catch (JsonProcessingException ex) { throw new IllegalStateException("无法读取设计快照。", ex); } }
    public void requireValid(String requirementSpecJson, String drawingSpecJson, String validationIssuesJson, String expectedSha256) {
        String actual = sha256(requirementSpecJson, drawingSpecJson, validationIssuesJson);
        if (!actual.equalsIgnoreCase(expectedSha256)) throw new SnapshotIntegrityException("设计修订快照完整性校验失败。");
    }

    public String sha256(String requirementSpecJson, String drawingSpecJson, String validationIssuesJson) {
        try { MessageDigest digest = MessageDigest.getInstance("SHA-256"); return HexFormat.of().formatHex(digest.digest((requirementSpecJson + "\n" + drawingSpecJson + "\n" + validationIssuesJson).getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256不可用。", ex); }
    }
}
