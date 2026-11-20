package com.manulife.electrical.service;

import com.manulife.electrical.model.DeviceSpec;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class SvgDrawingService {

    private static final Set<String> POWER_TYPES = Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "VFD", "TERMINAL_BLOCK", "MOTOR");
    private static final Set<String> CONTROL_TYPES = Set.of("CONTROL_FUSE", "ESTOP_NC", "PUSHBUTTON_NC", "OVERLOAD_NC", "SELECTOR", "PUSHBUTTON_NO", "REMOTE_CONTACT_NO", "CONTACTOR_AUX_NO", "CONTACTOR_COIL");
    private final SymbolLibraryService symbolLibraryService;

    public SvgDrawingService(SymbolLibraryService symbolLibraryService) {
        this.symbolLibraryService = symbolLibraryService;
    }

    public String render(DrawingSpec spec) {
        StringBuilder svg = startSvg(spec);
        renderSeries(svg, spec.devices().stream().filter(device -> POWER_TYPES.contains(device.type())).toList(), 80, 210, 52);
        svg.append(text(55, 335, "section", "控制回路"));
        renderControl(svg, spec.devices().stream().filter(device -> CONTROL_TYPES.contains(device.type())).toList());
        svg.append(text(55, 600, "section", "DCS I/O"));
        renderSeries(svg, spec.devices().stream().filter(device -> device.type().startsWith("DCS")).toList(), 90, 660, 65);
        svg.append("<rect x=\"45\" y=\"760\" width=\"1310\" height=\"75\" fill=\"#fff7d6\" stroke=\"#d97706\"/>");
        svg.append(text(65, 792, "label", "工程预览：短路能力、保护整定、电缆选型、急停安全等级及DCS接点类型未经确认，不得签发施工图。"));
        svg.append(text(1110, 820, "small", "图框 ENTERPRISE_A3"));
        svg.append("</svg>");
        return svg.toString();
    }

    private StringBuilder startSvg(DrawingSpec spec) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"1400\" height=\"900\" viewBox=\"0 0 1400 900\">");
        svg.append("<style>text{font-family:Arial,'Microsoft YaHei',sans-serif;fill:#111}.wire{stroke:#111;stroke-width:2;fill:none}.device{stroke:#111;stroke-width:2;fill:#fff}.title{font-size:25px;font-weight:bold}.section{font-size:21px;font-weight:bold}.label{font-size:16px}.small{font-size:13px}</style>");
        svg.append("<rect x=\"20\" y=\"20\" width=\"1360\" height=\"860\" fill=\"white\" stroke=\"#111\" stroke-width=\"2\"/>");
        svg.append(text(50, 58, "title", escape(spec.title())));
        svg.append(text(50, 86, "small", "图号: " + escape(spec.drawingNumber()) + "　模板: " + escape(spec.templateId()) + "　版本: " + escape(spec.revision())));
        svg.append(text(55, 130, "section", "主回路"));
        return svg;
    }

    private void renderControl(StringBuilder svg, List<DeviceSpec> devices) {
        double x = 75;
        double y = 430;
        double right = -1;
        for (DeviceSpec device : devices) {
            if ("CONTACTOR_AUX_NO".equals(device.type()) && "RUN_FEEDBACK_CONTACT".equals(device.function())) continue;
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            if (right > 0) svg.append(line(right, y, x, y));
            svg.append(renderSymbol(device, symbol, x, y));
            right = x + symbol.width() * 2.2;
            x = right + 35;
            if (x > 1260) { x = 75; y += 105; right = -1; }
        }
    }

    private void renderSeries(StringBuilder svg, List<DeviceSpec> devices, double startX, double y, double gap) {
        double x = startX;
        double right = -1;
        for (DeviceSpec device : devices) {
            SymbolDefinition symbol = symbolLibraryService.get(device.symbolId());
            if (right > 0) svg.append(line(right, y, x, y));
            svg.append(renderSymbol(device, symbol, x, y));
            right = x + symbol.width() * 2.2;
            x = right + gap;
        }
    }

    private String renderSymbol(DeviceSpec device, SymbolDefinition symbol, double x, double y) {
        double width = symbol.width() * 2.2;
        double height = symbol.height() * 2.2;
        String shape = "IEC_MOTOR_3P".equals(symbol.id())
                ? "<circle class=\"device\" cx=\"" + (x + width / 2) + "\" cy=\"" + y + "\" r=\"" + (height / 2) + "\"/>"
                : "<rect class=\"device\" x=\"" + x + "\" y=\"" + (y - height / 2) + "\" width=\"" + width + "\" height=\"" + height + "\"/>";
        return "<g>" + shape + text(x + 5, y + 4, "label", escape(device.tag())) + text(x, y + height / 2 + 18, "small", escape(symbol.displayName())) + "</g>";
    }

    private String line(double x1, double y1, double x2, double y2) { return "<line class=\"wire\" x1=\"" + x1 + "\" y1=\"" + y1 + "\" x2=\"" + x2 + "\" y2=\"" + y2 + "\"/>"; }
    private String text(double x, double y, String cssClass, String value) { return "<text x=\"" + x + "\" y=\"" + y + "\" class=\"" + cssClass + "\">" + value + "</text>"; }
    private String escape(String value) { return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }
}
