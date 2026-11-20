package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class DxfImportService {

    private static final int MAX_BYTES = 25 * 1024 * 1024;
    private static final int MAX_PAIRS = 2_000_000;
    private static final Set<String> SUPPORTED_BLOCK_ENTITIES = Set.of("LINE", "ARC", "CIRCLE", "LWPOLYLINE", "POLYLINE", "VERTEX", "SEQEND", "TEXT", "MTEXT", "ATTDEF", "SOLID", "TRACE");

    public DxfImportResult parse(String fileName, byte[] content) {
        if (content == null || content.length == 0) throw new IllegalArgumentException("DXF文件不能为空。");
        if (content.length > MAX_BYTES) throw new IllegalArgumentException("DXF文件不能超过25MB。");
        if (containsBinarySignature(content)) throw new IllegalArgumentException("当前版本只支持ASCII DXF，请另存为ASCII DXF。");
        String text = decode(content);
        if (!text.contains("SECTION") || !text.contains("EOF")) throw new IllegalArgumentException("文件不是有效的ASCII DXF。");
        List<Pair> pairs = pairs(text);
        Map<String,DxfLayerDefinition> layers = new LinkedHashMap<>();
        Map<String,DxfBlockDefinition> blocks = new LinkedHashMap<>();
        List<DxfInsertDefinition> inserts = new ArrayList<>();
        Set<String> styles = new LinkedHashSet<>();
        List<String> warnings = new ArrayList<>();
        parseTables(pairs, layers, styles);
        parseBlocks(pairs, blocks, warnings);
        parseInserts(pairs, inserts);
        if (layers.isEmpty()) warnings.add("未找到LAYER表。");
        if (blocks.isEmpty()) warnings.add("未找到可复用BLOCK。");
        List<String> titleBlocks = blocks.values().stream().filter(this::looksLikeTitleBlock).map(DxfBlockDefinition::name).toList();
        return new DxfImportResult(fileName, valueAfter(pairs, "$ACADVER"), "UTF-8", pairs.size(), List.copyOf(layers.values()),
                List.copyOf(blocks.values()), List.copyOf(inserts), List.copyOf(styles), titleBlocks, List.copyOf(warnings));
    }

    public SymbolMappingResponse validateMapping(SymbolMappingRequest request, DxfImportResult result, SymbolLibraryService symbols) {
        SymbolDefinition symbol = symbols.get(request.symbolId());
        DxfBlockDefinition block = result.blocks().stream().filter(item -> item.name().equalsIgnoreCase(request.enterpriseBlockName())).findFirst().orElse(null);
        List<String> issues = new ArrayList<>();
        if (block == null) issues.add("DXF中不存在块：" + request.enterpriseBlockName());
        List<String> tags = block == null ? List.of() : block.attributes().stream().map(DxfAttributeDefinition::tag).filter(Objects::nonNull).map(String::toUpperCase).toList();
        for (String required : symbol.attributeNames()) if (!tags.contains(required.toUpperCase())) issues.add("块缺少建议属性：" + required);
        if (block != null && block.entities().isEmpty()) issues.add("企业块不包含支持的可复制实体。");
        return new SymbolMappingResponse(symbol.id(), request.enterpriseBlockName(), request.sourceFile(), symbol.attributeNames(), issues.isEmpty(), List.copyOf(issues));
    }

    private void parseTables(List<Pair> pairs, Map<String,DxfLayerDefinition> layers, Set<String> styles) {
        for (int index = 0; index < pairs.size(); index++) {
            Pair pair = pairs.get(index);
            if (pair.code == 0 && "LAYER".equals(pair.value)) {
                Entity entity = entity(pairs, index);
                String name = entity.first(2); int flags = entity.integer(70, 0);
                if (name != null) layers.put(name, new DxfLayerDefinition(name, entity.integer(62, 7), entity.firstOr(6, "CONTINUOUS"), (flags & 1) != 0, (flags & 4) != 0));
            }
            if (pair.code == 0 && "STYLE".equals(pair.value)) { String name = entity(pairs, index).first(2); if (name != null) styles.add(name); }
        }
    }

    private void parseBlocks(List<Pair> pairs, Map<String,DxfBlockDefinition> blocks, List<String> warnings) {
        for (int index = 0; index < pairs.size(); index++) {
            if (pairs.get(index).code != 0 || !"BLOCK".equals(pairs.get(index).value)) continue;
            Entity header = entity(pairs, index);
            String name = header.firstOr(2, header.first(3));
            if (name == null || name.startsWith("*")) continue;
            Set<String> types = new LinkedHashSet<>(); Set<String> layerNames = new LinkedHashSet<>();
            List<DxfAttributeDefinition> attributes = new ArrayList<>(); List<DxfEntityDefinition> definitions = new ArrayList<>();
            int count = 0;
            for (int cursor = header.end; cursor < pairs.size();) {
                Pair current = pairs.get(cursor);
                if (current.code == 0 && "ENDBLK".equals(current.value)) break;
                if (current.code != 0) { cursor++; continue; }
                Entity child = entity(pairs, cursor); count++; types.add(current.value);
                String layer = child.first(8); if (layer != null) layerNames.add(layer);
                if ("ATTDEF".equals(current.value)) attributes.add(new DxfAttributeDefinition(child.first(2), child.first(3), child.first(1), child.number(10, 0), child.number(20, 0), child.number(40, 0)));
                if (SUPPORTED_BLOCK_ENTITIES.contains(current.value)) definitions.add(new DxfEntityDefinition(current.value, child.withHeader(current.value)));
                else warnings.add("块 " + name + " 包含暂不支持复制的实体：" + current.value);
                cursor = child.end;
            }
            blocks.put(name, new DxfBlockDefinition(name, header.number(10, 0), header.number(20, 0), count, List.copyOf(types),
                    List.copyOf(layerNames), List.copyOf(attributes), List.copyOf(definitions)));
        }
    }

    private void parseInserts(List<Pair> pairs, List<DxfInsertDefinition> inserts) {
        for (int index = 0; index < pairs.size(); index++) {
            if (pairs.get(index).code != 0 || !"INSERT".equals(pairs.get(index).value)) continue;
            Entity insert = entity(pairs, index); Map<String,String> attributes = new LinkedHashMap<>(); int cursor = insert.end;
            while (cursor < pairs.size() && pairs.get(cursor).code == 0 && "ATTRIB".equals(pairs.get(cursor).value)) {
                Entity attribute = entity(pairs, cursor); String tag = attribute.first(2); if (tag != null) attributes.put(tag, attribute.firstOr(1, "")); cursor = attribute.end;
            }
            inserts.add(new DxfInsertDefinition(insert.first(2), insert.firstOr(8, "0"), insert.number(10, 0), insert.number(20, 0),
                    insert.number(50, 0), insert.number(41, 1), insert.number(42, 1), Map.copyOf(attributes)));
        }
    }

    private String decode(byte[] content) { return new String(content, StandardCharsets.UTF_8); }
    private List<Pair> pairs(String text) {
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        if (lines.length / 2 > MAX_PAIRS) throw new IllegalArgumentException("DXF内容过大。");
        List<Pair> output = new ArrayList<>();
        for (int index = 0; index + 1 < lines.length; index += 2) {
            try { output.add(new Pair(Integer.parseInt(lines[index].trim()), lines[index + 1])); }
            catch (NumberFormatException ex) { throw new IllegalArgumentException("DXF组码格式错误，行：" + (index + 1)); }
        }
        return output;
    }
    private Entity entity(List<Pair> pairs, int start) { int end = start + 1; while (end < pairs.size() && pairs.get(end).code != 0) end++; return new Entity(pairs.subList(start + 1, end), end); }
    private String valueAfter(List<Pair> pairs, String marker) { for (int i = 0; i + 1 < pairs.size(); i++) if (pairs.get(i).code == 9 && marker.equals(pairs.get(i).value.trim())) return pairs.get(i + 1).value.trim(); return null; }
    private boolean looksLikeTitleBlock(DxfBlockDefinition block) { String upper = block.name().toUpperCase(Locale.ROOT); return upper.contains("TITLE") || upper.contains("BORDER") || upper.contains("FRAME") || block.attributes().stream().map(DxfAttributeDefinition::tag).filter(Objects::nonNull).map(String::toUpperCase).anyMatch(tag -> Set.of("DRAWING_NO", "DRAWING_NUMBER", "TITLE", "REV", "REVISION").contains(tag)); }
    private boolean containsBinarySignature(byte[] content) { String prefix = new String(content, 0, Math.min(content.length, 32), StandardCharsets.ISO_8859_1); return prefix.startsWith("AutoCAD Binary DXF"); }
    private record Pair(int code, String value) {}
    private static final class Entity {
        private final List<Pair> values; private final int end;
        private Entity(List<Pair> values, int end) { this.values = values; this.end = end; }
        private String first(int code) { return values.stream().filter(pair -> pair.code == code).map(pair -> pair.value.trim()).findFirst().orElse(null); }
        private String firstOr(int code, String fallback) { String value = first(code); return value == null ? fallback : value; }
        private Integer integer(int code, Integer fallback) { try { String value = first(code); return value == null ? fallback : Integer.valueOf(value); } catch (NumberFormatException ex) { return fallback; } }
        private Double number(int code, double fallback) { try { String value = first(code); return value == null ? fallback : Double.valueOf(value); } catch (NumberFormatException ex) { return fallback; } }
        private List<DxfGroupCode> withHeader(String type) { List<DxfGroupCode> groups = new ArrayList<>(); groups.add(new DxfGroupCode(0, type)); for (Pair value : values) groups.add(new DxfGroupCode(value.code, value.value)); return List.copyOf(groups); }
    }
}
