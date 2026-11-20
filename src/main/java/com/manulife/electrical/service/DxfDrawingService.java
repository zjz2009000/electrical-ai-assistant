package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class DxfDrawingService {

    private static final Set<String> POWER_DEVICE_TYPES = Set.of("MCCB", "CONTACTOR", "OVERLOAD_RELAY", "VFD", "TERMINAL_BLOCK", "MOTOR");
    private final SymbolLibraryService symbolLibraryService;

    public DxfDrawingService(SymbolLibraryService symbolLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
    }

    public String render(DrawingSpec spec) {
        StringBuilder dxf = new StringBuilder();
        pair(dxf, 0, "SECTION");
        pair(dxf, 2, "HEADER");
        pair(dxf, 0, "ENDSEC");
        renderBlocks(dxf);
        pair(dxf, 0, "SECTION");
        pair(dxf, 2, "ENTITIES");
        rectangle(dxf, 0, 0, 420, 297, "BORDER");
        text(dxf, 10, 282, 5, ascii(spec.drawingNumber() + " " + spec.loadTag()), "TEXT");

        List<DeviceSpec> powerDevices = spec.devices().stream().filter(device -> POWER_DEVICE_TYPES.contains(device.type())).toList();
        double x = 30;
        double y = 190;
        for (DeviceSpec device : powerDevices) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            insert(dxf, symbol.blockName(), x, y, device.tag());
            if (!"MOTOR".equals(device.type())) line(dxf, x + 24, y, x + 55, y, "WIRE");
            x += 55;
        }
        text(dxf, 10, 15, 3, "ENGINEERING PREVIEW - NOT FOR CONSTRUCTION", "TEXT");
        pair(dxf, 0, "ENDSEC");
        pair(dxf, 0, "EOF");
        return dxf.toString();
    }

    private void renderBlocks(StringBuilder dxf) {
        pair(dxf, 0, "SECTION");
        pair(dxf, 2, "BLOCKS");
        blockRectangle(dxf, "QF_3P", 24, 18);
        blockRectangle(dxf, "KM_COIL", 22, 12);
        blockRectangle(dxf, "KM_NO", 18, 10);
        blockRectangle(dxf, "FR_3P", 24, 18);
        blockRectangle(dxf, "VFD", 34, 28);
        blockRectangle(dxf, "TERMINAL", 8, 8);
        blockRectangle(dxf, "DCS_DI", 26, 12);
        blockRectangle(dxf, "DCS_DO", 26, 12);
        blockCircle(dxf, "MOTOR_3P", 12);
        pair(dxf, 0, "ENDSEC");
    }

    private void blockRectangle(StringBuilder dxf, String name, double width, double height) {
        blockStart(dxf, name);
        rectangle(dxf, 0, -height / 2, width, height / 2, "SYMBOL");
        blockEnd(dxf);
    }

    private void blockCircle(StringBuilder dxf, String name, double radius) {
        blockStart(dxf, name);
        circle(dxf, radius, 0, radius, "SYMBOL");
        blockEnd(dxf);
    }

    private void blockStart(StringBuilder dxf, String name) {
        pair(dxf, 0, "BLOCK");
        pair(dxf, 8, "0");
        pair(dxf, 2, name);
        pair(dxf, 70, 0);
        pair(dxf, 10, 0);
        pair(dxf, 20, 0);
        pair(dxf, 30, 0);
        pair(dxf, 3, name);
        pair(dxf, 1, "");
    }

    private void blockEnd(StringBuilder dxf) {
        pair(dxf, 0, "ENDBLK");
        pair(dxf, 8, "0");
    }

    private void insert(StringBuilder dxf, String blockName, double x, double y, String tag) {
        pair(dxf, 0, "INSERT");
        pair(dxf, 8, "DEVICE");
        pair(dxf, 2, blockName);
        pair(dxf, 10, x);
        pair(dxf, 20, y);
        text(dxf, x, y - 18, 3, ascii(tag), "TEXT");
    }

    private void rectangle(StringBuilder dxf, double x1, double y1, double x2, double y2, String layer) {
        line(dxf, x1, y1, x2, y1, layer);
        line(dxf, x2, y1, x2, y2, layer);
        line(dxf, x2, y2, x1, y2, layer);
        line(dxf, x1, y2, x1, y1, layer);
    }

    private void line(StringBuilder dxf, double x1, double y1, double x2, double y2, String layer) {
        pair(dxf, 0, "LINE");
        pair(dxf, 8, layer);
        pair(dxf, 10, x1);
        pair(dxf, 20, y1);
        pair(dxf, 11, x2);
        pair(dxf, 21, y2);
    }

    private void circle(StringBuilder dxf, double x, double y, double radius, String layer) {
        pair(dxf, 0, "CIRCLE");
        pair(dxf, 8, layer);
        pair(dxf, 10, x);
        pair(dxf, 20, y);
        pair(dxf, 40, radius);
    }

    private void text(StringBuilder dxf, double x, double y, double height, String value, String layer) {
        pair(dxf, 0, "TEXT");
        pair(dxf, 8, layer);
        pair(dxf, 10, x);
        pair(dxf, 20, y);
        pair(dxf, 40, height);
        pair(dxf, 1, value);
    }

    private void pair(StringBuilder dxf, Integer code, Object value) {
        dxf.append(code).append('\n').append(value).append('\n');
    }

    private String ascii(String value) {
        return value == null ? "" : value.replaceAll("[^\\x20-\\x7E]", "_");
    }
}
