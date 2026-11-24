package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class SvgDrawingService {

    private final SymbolLibraryService symbols;

    public SvgDrawingService(SymbolLibraryService symbols) { this.symbols = symbols; }

    public String render(DrawingSpec spec) {
        Layout layout = Layout.create(spec);
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"1500\" height=\"980\" viewBox=\"0 0 1500 980\">");
        svg.append("<style>text{font-family:Arial,'Microsoft YaHei',sans-serif;fill:#111}.wire{stroke:#111;stroke-width:2;fill:none}.power{stroke:#b91c1c}.control{stroke:#1d4ed8}.dcs{stroke:#047857}.pe{stroke:#15803d;stroke-dasharray:6 4}.shield{stroke:#0891b2;stroke-width:2;fill:none;stroke-dasharray:10 6}.shield-note{fill:#0e7490;font-size:12px;font-weight:700}.shield-tag{fill:#0e7490;font-size:13px;font-weight:800}.shield-note-end{text-anchor:end}.shield-earth{stroke:#0891b2;stroke-width:2;fill:none}.device{stroke:#111;stroke-width:2;fill:#fff}.title{font-size:25px;font-weight:bold}.section{font-size:19px;font-weight:bold}.label{font-size:14px}.small{font-size:12px}.junction{fill:#111}</style>");
        svg.append("<rect x=\"20\" y=\"20\" width=\"1460\" height=\"940\" fill=\"white\" stroke=\"#111\" stroke-width=\"2\"/>");
        svg.append(text(50, 55, "title", esc(spec.title())));
        svg.append(text(50, 82, "small", "图号: " + esc(spec.drawingNumber()) + "　模板: " + esc(spec.templateId()) + "　版本: " + esc(spec.revision())));
        svg.append(text(45, 120, "section", "主回路"));
        svg.append(text(45, 350, "section", "控制回路"));
        svg.append(text(45, 695, "section", "DCS I/O 与反馈"));
        for (DeviceSpec device : spec.devices()) svg.append(drawDevice(device, layout.boxes.get(device.tag())));
        for (NetSpec net : spec.nets()) svg.append(drawNet(net, layout));
        svg.append("<rect x=\"45\" y=\"875\" width=\"1410\" height=\"55\" fill=\"#fff7d6\" stroke=\"#d97706\"/>");
        svg.append(text(65, 908, "label", "拓扑已按NetSpec绘制；短路能力、保护整定、DCS干/湿接点和急停安全等级仍需确认。"));
        svg.append("</svg>");
        return svg.toString();
    }

    private String drawDevice(DeviceSpec device, Box box) {
        if (box == null) return "";
        SymbolDefinition symbol = symbols.get(device.symbolId());
        StringBuilder result = new StringBuilder("<g>");
        if ("IEC_MOTOR_3P".equals(symbol.id())) result.append("<circle class=\"device\" cx=\"").append(box.centerX()).append("\" cy=\"").append(box.centerY()).append("\" r=\"").append(Math.min(box.w, box.h) / 2).append("\"/>");
        else result.append("<rect class=\"device\" x=\"").append(box.x).append("\" y=\"").append(box.y).append("\" width=\"").append(box.w).append("\" height=\"").append(box.h).append("\"/>");
        result.append(text(box.x + 4, box.centerY() + 4, "label", esc(displayTag(device))));
        result.append(text(box.x, box.y + box.h + 15, "small", esc(symbol.displayName())));
        result.append("</g>");
        return result.toString();
    }

    private String drawNet(NetSpec net, Layout layout) {
        if ("SHIELD".equalsIgnoreCase(net.circuitType())) return drawShieldNet(net, layout);
        List<Point> points = net.terminals().stream().map(layout::terminal).filter(Objects::nonNull).toList();
        if (points.size() < 2) return "";
        Point root = points.get(0);
        String css = switch (net.circuitType()) { case "POWER" -> "wire power"; case "DCS", "FIRE" -> "wire dcs"; case "PE" -> "wire pe"; case "SHIELD" -> "wire shield"; default -> "wire control"; };
        StringBuilder path = new StringBuilder();
        for (int index = 1; index < points.size(); index++) {
            Point target = points.get(index);
            double middleX = (root.x + target.x) / 2;
            path.append("<path class=\"").append(css).append("\" d=\"M ").append(root.x).append(' ').append(root.y)
                    .append(" H ").append(middleX).append(" V ").append(target.y).append(" H ").append(target.x).append("\"/>");
        }
        if (points.size() > 2) path.append("<circle class=\"junction\" cx=\"").append(root.x).append("\" cy=\"").append(root.y).append("\" r=\"4\"/>");
        path.append(text(root.x + 3, root.y - 5, "small", esc(net.netNumber())));
        return path.toString();
    }

    private String drawShieldNet(NetSpec net, Layout layout) {
        Point source = layout.terminal("AO1.SHIELD");
        Point earth = layout.terminal("DCS_EARTH");
        if (source == null || earth == null) return "";
        double routeY = 835.0;
        double labelX = Math.min(source.x + 110.0, 760.0);
        double earthX = Math.min(earth.x, 1180.0);
        StringBuilder result = new StringBuilder("<g class=\"shield-network\">");
        result.append("<path class=\"wire shield\" d=\"M ").append(source.x).append(' ').append(source.y)
                .append(" V ").append(routeY).append(" H ").append(earthX).append("\"/>");
        result.append(text(labelX, routeY - 10.0, "shield-tag", esc(net.netNumber())));
        result.append(text(labelX, routeY + 22.0, "shield-note", "FIELD END: ISOLATED / UNCONNECTED"));
        result.append(drawShieldEarthSymbol(earthX, routeY));
        result.append(text(earthX - 12.0, routeY - 42.0, "shield-note shield-note-end", "DCS_EARTH"));
        result.append(text(earthX - 12.0, routeY - 25.0, "shield-note shield-note-end", "DCS SIDE SINGLE-POINT GROUND"));
        result.append("</g>");
        return result.toString();
    }
    private String drawShieldEarthSymbol(double x, double y) {
        return "<g class=\"shield-earth\"><line x1=\"" + x + "\" y1=\"" + y + "\" x2=\"" + x + "\" y2=\"" + (y + 15) + "\"/>"
                + "<line x1=\"" + (x - 12) + "\" y1=\"" + (y + 15) + "\" x2=\"" + (x + 12) + "\" y2=\"" + (y + 15) + "\"/>"
                + "<line x1=\"" + (x - 8) + "\" y1=\"" + (y + 21) + "\" x2=\"" + (x + 8) + "\" y2=\"" + (y + 21) + "\"/>"
                + "<line x1=\"" + (x - 4) + "\" y1=\"" + (y + 27) + "\" x2=\"" + (x + 4) + "\" y2=\"" + (y + 27) + "\"/></g>";
    }
    private String displayTag(DeviceSpec device) { return device.attributes().getOrDefault("DEVICE_TAG", device.tag()); }
    private String text(double x, double y, String cssClass, String value) { return "<text x=\"" + x + "\" y=\"" + y + "\" class=\"" + cssClass + "\">" + value + "</text>"; }
    private String esc(String value) { return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    private record Point(double x, double y) {}
    private record Box(double x, double y, double w, double h) { double centerX() { return x + w / 2; } double centerY() { return y + h / 2; } }

    private static final class Layout {
        private final Map<String, Box> boxes = new LinkedHashMap<>();
        private final Map<String, Point> terminals = new HashMap<>();
        private final Map<String, Point> externals = new HashMap<>();

        static Layout create(DrawingSpec spec) {
            Layout layout = new Layout();
            layout.externals.put("SOURCE.L1/L2/L3", new Point(55, 210));
            layout.externals.put("SOURCE.PE", new Point(55, 300));
            layout.externals.put("CONTROL_L", new Point(55, 430));
            layout.externals.put("CONTROL_N", new Point(1425, 430));
            layout.externals.put("DI_SUPPLY", new Point(55, 780));
            layout.externals.put("DI_COMMON", new Point(1425, 780));
            layout.externals.put("FIRE_SIGNAL", new Point(55, 720));
            layout.externals.put("FIRE_COMMON", new Point(1425, 720)); layout.externals.put("DCS_EARTH", new Point(1180, 835));
            double powerX = 130;
            double controlX = 130;
            double dcsX = 130;
            for (DeviceSpec device : spec.devices()) {
                double width = Math.max(55, 2.2 * 18);
                double height = 42;
                double x;
                double y;
                if (Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "VFD", "TERMINAL_BLOCK", "MOTOR").contains(device.type())) { x = powerX; y = 185; powerX += 190; }
                else if (device.type().startsWith("DCS") || Set.of("OVERLOAD_NO", "SELECTOR_AUX_NO", "RELAY_COIL").contains(device.type())) { x = dcsX; y = 755; dcsX += 155; }
                else { x = controlX; y = 405; controlX += 110; if (controlX > 1320) { controlX = 130; y = 525; } }
                Box box = new Box(x, y, width, height);
                layout.boxes.put(device.tag(), box);
                List<String> names = switch (device.type()) {
                    case "MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "VFD", "TERMINAL_BLOCK" -> List.of("IN", "OUT", "PE");
                    case "MOTOR" -> List.of("U/V/W", "PE");
                    default -> List.of();
                };
                for (String terminal : names) layout.terminals.put(device.tag() + "." + terminal, terminalPoint(box, terminal));
                SymbolDefinition symbol = new SymbolLibraryService().get(device.symbolId());
                int count = symbol.terminals().size();
                for (int index = 0; index < count; index++) {
                    String terminal = symbol.terminals().get(index);
                    layout.terminals.putIfAbsent(device.tag() + "." + terminal, contactPoint(box, index, count));
                }
            }
            return layout;
        }

        Point terminal(String reference) { return terminals.getOrDefault(reference, externals.get(reference)); }
        private static Point terminalPoint(Box box, String terminal) { if ("IN".equals(terminal) || "U/V/W".equals(terminal)) return new Point(box.x, box.centerY()); if ("PE".equals(terminal)) return new Point(box.centerX(), box.y + box.h); return new Point(box.x + box.w, box.centerY()); }
        private static Point contactPoint(Box box, int index, int total) { return index % 2 == 0 ? new Point(box.x, box.centerY()) : new Point(box.x + box.w, box.centerY()); }
    }
}
