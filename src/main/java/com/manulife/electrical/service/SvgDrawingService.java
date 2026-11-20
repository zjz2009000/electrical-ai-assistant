package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class SvgDrawingService {

    private static final Set<String> POWER_DEVICE_TYPES = Set.of("MCCB", "CONTACTOR", "OVERLOAD_RELAY", "VFD", "TERMINAL_BLOCK", "MOTOR");
    private final SymbolLibraryService symbolLibraryService;

    public SvgDrawingService(SymbolLibraryService symbolLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
    }

    public String render(DrawingSpec spec) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"1400\" height=\"900\" viewBox=\"0 0 1400 900\">");
        svg.append("<style>text{font-family:Arial,'Microsoft YaHei',sans-serif;fill:#111}.wire{stroke:#111;stroke-width:2;fill:none}.device{stroke:#111;stroke-width:2;fill:#fff}.title{font-size:25px;font-weight:bold}.label{font-size:18px}.small{font-size:14px}</style>");
        svg.append("<rect x=\"20\" y=\"20\" width=\"1360\" height=\"860\" fill=\"white\" stroke=\"#111\" stroke-width=\"2\"/>");
        svg.append(text(50, 60, "title", escape(spec.title())));
        svg.append(text(50, 90, "small", "图号: " + escape(spec.drawingNumber()) + "　模板: " + escape(spec.templateId()) + "　版本: " + escape(spec.revision())));

        List<DeviceSpec> powerDevices = spec.devices().stream().filter(device -> POWER_DEVICE_TYPES.contains(device.type())).toList();
        double x = 100;
        double y = 230;
        double previousRight = -1;
        for (DeviceSpec device : powerDevices) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            double width = symbol.width() * 3;
            if (previousRight > 0) svg.append(line(previousRight, y, x, y));
            svg.append(renderSymbol(device, symbol, x, y));
            previousRight = x + width;
            x = previousRight + 70;
        }

        svg.append(text(60, 390, "title", "DCS / 控制接口"));
        double controlX = 100;
        for (DeviceSpec device : spec.devices().stream().filter(value -> value.type().startsWith("DCS")).toList()) {
            svg.append(renderSymbol(device, symbolLibraryService.get(device.symbolId()), controlX, 450));
            controlX += 180;
        }

        svg.append("<rect x=\"50\" y=\"730\" width=\"1300\" height=\"100\" fill=\"#fff7d6\" stroke=\"#d97706\"/>");
        svg.append(text(70, 770, "label", "工程预览：短路能力、保护整定、电缆选型及安全回路未经确认，不得签发施工图。"));
        svg.append(text(1040, 815, "small", "企业图框占位 ENTERPRISE_A3"));
        svg.append("</svg>");
        return svg.toString();
    }

    private String renderSymbol(DeviceSpec device, SymbolDefinition symbol, double x, double y) {
        double width = symbol.width() * 3;
        double height = symbol.height() * 3;
        StringBuilder svg = new StringBuilder("<g>");
        if ("IEC_MOTOR_3P".equals(symbol.id())) {
            svg.append("<circle class=\"device\" cx=\"").append(x + width / 2).append("\" cy=\"").append(y).append("\" r=\"").append(height / 2).append("\"/>");
        } else {
            svg.append("<rect class=\"device\" x=\"").append(x).append("\" y=\"").append(y - height / 2).append("\" width=\"").append(width).append("\" height=\"").append(height).append("\"/>");
        }
        svg.append(text(x + 8, y + 5, "label", escape(device.tag())));
        svg.append(text(x, y + height / 2 + 22, "small", escape(symbol.displayName())));
        svg.append("</g>");
        return svg.toString();
    }

    private String line(double x1, double y1, double x2, double y2) {
        return "<line class=\"wire\" x1=\"" + x1 + "\" y1=\"" + y1 + "\" x2=\"" + x2 + "\" y2=\"" + y2 + "\"/>";
    }

    private String text(double x, double y, String cssClass, String value) {
        return "<text x=\"" + x + "\" y=\"" + y + "\" class=\"" + cssClass + "\">" + value + "</text>";
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
