package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class DxfDrawingService {

    private static final Set<String> POWER_TYPES = Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "VFD", "TERMINAL_BLOCK", "MOTOR");
    private static final Set<String> CONTROL_TYPES = Set.of("CONTROL_FUSE", "ESTOP_NC", "PUSHBUTTON_NC", "OVERLOAD_NC", "SELECTOR", "PUSHBUTTON_NO", "RELAY_AUX_NO", "CONTACTOR_AUX_NO", "CONTACTOR_COIL");
    private final SymbolLibraryService symbolLibraryService;
    private final EnterpriseSymbolMappingService mappingService;

    public DxfDrawingService(SymbolLibraryService symbolLibraryService, EnterpriseSymbolMappingService mappingService) {
        this.symbolLibraryService = symbolLibraryService;
        this.mappingService = mappingService;
    }

    public String render(DrawingSpec spec) {
        StringBuilder dxf = new StringBuilder();
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "HEADER"); pair(dxf, 0, "ENDSEC");
        renderBlocks(dxf);
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "ENTITIES");
        rectangle(dxf, 0, 0, 420, 297, "BORDER");
        text(dxf, 10, 283, 5, ascii(spec.drawingNumber() + " " + spec.loadTag()), "TEXT");
        text(dxf, 10, 265, 4, "POWER CIRCUIT", "TEXT");
        renderSeries(dxf, spec.devices().stream().filter(device -> POWER_TYPES.contains(device.type())).toList(), 25, 225, 52);
        text(dxf, 10, 175, 4, "CONTROL CIRCUIT", "TEXT");
        renderControl(dxf, spec.devices().stream().filter(device -> CONTROL_TYPES.contains(device.type())).toList());
        text(dxf, 10, 72, 4, "DCS IO", "TEXT");
        renderSeries(dxf, spec.devices().stream().filter(device -> device.type().startsWith("DCS")).toList(), 25, 45, 65);
        text(dxf, 10, 12, 3, "ENGINEERING PREVIEW - NOT FOR CONSTRUCTION", "TEXT");
        pair(dxf, 0, "ENDSEC"); pair(dxf, 0, "EOF");
        return dxf.toString();
    }

    private void renderControl(StringBuilder dxf, List<DeviceSpec> devices) {
        double x = 25;
        double y = 135;
        double previousRight = -1;
        for (DeviceSpec device : devices) {
            if ("CONTACTOR_AUX_NO".equals(device.type()) && "RUN_FEEDBACK_CONTACT".equals(device.function())) continue;
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            if (previousRight > 0) line(dxf, previousRight, y, x, y, "CONTROL_WIRE");
            insert(dxf, resolveBlockName(symbol), x, y, displayTag(device));
            previousRight = x + symbol.width();
            x = previousRight + 18;
            if (x > 385) { x = 25; y -= 40; previousRight = -1; }
        }
    }

    private void renderSeries(StringBuilder dxf, List<DeviceSpec> devices, double startX, double y, double gap) {
        double x = startX;
        double previousRight = -1;
        for (DeviceSpec device : devices) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            if (previousRight > 0) line(dxf, previousRight, y, x, y, "WIRE");
            insert(dxf, resolveBlockName(symbol), x, y, displayTag(device));
            previousRight = x + symbol.width();
            x = previousRight + gap;
        }
    }

    private void renderBlocks(StringBuilder dxf) {
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "BLOCKS");
        for (SymbolDefinition symbol : symbolLibraryService.findAll()) {
            String blockName = resolveBlockName(symbol);
            if ("IEC_MOTOR_3P".equals(symbol.id())) blockCircle(dxf, blockName, symbol.height() / 2);
            else blockRectangle(dxf, blockName, symbol.width(), symbol.height());
        }
        pair(dxf, 0, "ENDSEC");
    }

    private String resolveBlockName(SymbolDefinition symbol) {
        return mappingService.resolveBlockName(symbol.id(), symbol.blockName());
    }

    private String displayTag(DeviceSpec device) {
        return device.attributes().getOrDefault("DEVICE_TAG", device.tag());
    }

    private void blockRectangle(StringBuilder dxf, String name, double width, double height) { blockStart(dxf, name); rectangle(dxf, 0, -height / 2, width, height / 2, "SYMBOL"); blockEnd(dxf); }
    private void blockCircle(StringBuilder dxf, String name, double radius) { blockStart(dxf, name); circle(dxf, radius, 0, radius, "SYMBOL"); blockEnd(dxf); }
    private void blockStart(StringBuilder dxf, String name) { pair(dxf, 0, "BLOCK"); pair(dxf, 8, "0"); pair(dxf, 2, name); pair(dxf, 70, 0); pair(dxf, 10, 0); pair(dxf, 20, 0); pair(dxf, 30, 0); pair(dxf, 3, name); pair(dxf, 1, ""); }
    private void blockEnd(StringBuilder dxf) { pair(dxf, 0, "ENDBLK"); pair(dxf, 8, "0"); }
    private void insert(StringBuilder dxf, String blockName, double x, double y, String tag) { pair(dxf, 0, "INSERT"); pair(dxf, 8, "DEVICE"); pair(dxf, 2, blockName); pair(dxf, 10, x); pair(dxf, 20, y); text(dxf, x, y - 12, 2.5, ascii(tag), "TEXT"); }
    private void rectangle(StringBuilder dxf, double x1, double y1, double x2, double y2, String layer) { line(dxf, x1, y1, x2, y1, layer); line(dxf, x2, y1, x2, y2, layer); line(dxf, x2, y2, x1, y2, layer); line(dxf, x1, y2, x1, y1, layer); }
    private void line(StringBuilder dxf, double x1, double y1, double x2, double y2, String layer) { pair(dxf, 0, "LINE"); pair(dxf, 8, layer); pair(dxf, 10, x1); pair(dxf, 20, y1); pair(dxf, 11, x2); pair(dxf, 21, y2); }
    private void circle(StringBuilder dxf, double x, double y, double radius, String layer) { pair(dxf, 0, "CIRCLE"); pair(dxf, 8, layer); pair(dxf, 10, x); pair(dxf, 20, y); pair(dxf, 40, radius); }
    private void text(StringBuilder dxf, double x, double y, double height, String value, String layer) { pair(dxf, 0, "TEXT"); pair(dxf, 8, layer); pair(dxf, 10, x); pair(dxf, 20, y); pair(dxf, 40, height); pair(dxf, 1, value); }
    private void pair(StringBuilder dxf, Integer code, Object value) { dxf.append(code).append('\n').append(value).append('\n'); }
    private String ascii(String value) { return value == null ? "" : value.replaceAll("[^\\x20-\\x7E]", "_"); }
}
