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
        svg.append("<style>text{font-family:Arial,'Microsoft YaHei',sans-serif;fill:#111}.wire{stroke:#111;stroke-width:2;fill:none}.power{stroke:#b91c1c}.control{stroke:#1d4ed8}.dcs{stroke:#047857}.pe{stroke:#15803d;stroke-dasharray:6 4}.shield{stroke:#0891b2;stroke-width:2;fill:none;stroke-dasharray:10 6}.shield-note{fill:#0e7490;font-size:12px;font-weight:700}.shield-tag{fill:#0e7490;font-size:13px;font-weight:800}.shield-note-end{text-anchor:end}.shield-earth{stroke:#0891b2;stroke-width:2;fill:none}.device{stroke:#111;stroke-width:2;fill:#fff}.device-tag{text-anchor:middle;font-size:14px;font-weight:700}.device-name{text-anchor:middle;font-size:12px}.net-label{font-size:11px;font-weight:700;paint-order:stroke;stroke:#fff;stroke-width:3px;stroke-linejoin:round}.net-label-middle{text-anchor:middle;dominant-baseline:auto}.net-label-attached{pointer-events:none}.net-label-collision-safe{paint-order:stroke;stroke:#fff;stroke-width:4px}.net-label-occupancy-safe{stroke-width:5px}.net-label-zone-power{fill:#7f1d1d}.net-label-zone-control{fill:#1e3a8a}.net-label-zone-dcs{fill:#065f46}.net-label-zone-pe{fill:#166534}.title{font-size:25px;font-weight:bold}.section{font-size:19px;font-weight:bold}.label{font-size:14px}.small{font-size:12px}.junction{fill:#111}</style>");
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
        result.append(text(box.centerX(), box.centerY() + 4, "device-tag", esc(displayTag(device))));
        List<String> nameLines = deviceNameLines(symbol.displayName());
        for (int index = 0; index < nameLines.size(); index++) result.append(text(box.centerX(), box.y + box.h + 18 + index * 14, "device-name", esc(nameLines.get(index))));
        result.append("</g>");
        return result.toString();
    }

    private String drawNet(NetSpec net, Layout layout) {
        if ("SHIELD".equalsIgnoreCase(net.circuitType())) return drawShieldNet(net, layout);
        List<Point> points = net.terminals().stream().map(layout::terminal).filter(Objects::nonNull).toList();
        if (points.size() < 2) return "";
        Point root = points.get(0);
        String css = switch (net.circuitType()) { case "POWER" -> "wire power"; case "DCS", "FIRE" -> "wire dcs"; case "PE" -> "wire pe"; default -> "wire control"; };
        StringBuilder path = new StringBuilder("<g class=\"net-group\">");
        Point firstTarget = points.get(1);
        for (int index = 1; index < points.size(); index++) {
            Point target = points.get(index);
            double middleX = (root.x + target.x) / 2.0;
            path.append("<path class=\"").append(css).append("\" d=\"M ").append(root.x).append(' ').append(root.y)
                    .append(" H ").append(middleX).append(" V ").append(target.y).append(" H ").append(target.x).append("\"/>");
        }
        if (points.size() > 2) path.append("<circle class=\"junction\" cx=\"").append(root.x).append("\" cy=\"").append(root.y).append("\" r=\"4\"/>");
        Point label = netLabelPoint(net, root, firstTarget);
        path.append(text(label.x, label.y, "net-label net-label-middle net-label-attached net-label-collision-safe net-label-occupancy-safe net-label-zone-" + netZone(net), esc(net.netNumber())));
        path.append("</g>");
        return path.toString();
    }
    private Point netLabelPoint(NetSpec net, Point root, Point target) {
        String zone = netZone(net);
        int slot = netLabelSlot(net.netNumber());
        double slotOffset = slot * 15.0;
        boolean crossZone = Math.abs(root.y - target.y) > 90.0;
        double labelX;
        double labelY;
        if (crossZone) {
            double verticalX = (root.x + target.x) / 2.0;
            labelX = clampLabelX(verticalX + 12.0 + denseControlLaneOffset(net.netNumber()));
            labelY = labelBaseline(zone) - 12.0 - slotOffset;
        } else {
            labelX = clampLabelX((root.x + target.x) / 2.0 + denseControlLaneOffset(net.netNumber()));
            labelY = Math.min(root.y, target.y) - 12.0 - slotOffset;
        }
        return new Point(labelX, clampLabelY(labelY, zone));
    }
    private double denseControlLaneOffset(String netNumber) {
        if (netNumber == null) return 0.0;
        return switch (netNumber) {
            case "C011" -> -28.0;
            case "C012" -> 0.0;
            case "C013" -> 30.0;
            case "C014" -> 12.0;
            default -> 0.0;
        };
    }    private double labelBaseline(String zone) {
        return switch (zone) { case "power" -> 175.0; case "control" -> 390.0; case "dcs" -> 740.0; case "pe" -> 280.0; default -> 390.0; };
    }    private Point pointInZone(Point root, Point target, String zone) {
        double zoneY = switch (zone) { case "power" -> 206.0; case "control" -> 426.0; case "dcs" -> 776.0; case "pe" -> 298.0; default -> target.y; };
        return Math.abs(root.y - zoneY) <= Math.abs(target.y - zoneY) ? root : target;
    }
    private double clampLabelX(double value) {
        return Math.max(70.0, Math.min(value, 1180.0));
    }
    private double clampLabelY(double value, String zone) {
        return switch (zone) {
            case "power" -> Math.max(125.0, Math.min(value, 168.0));
            case "control" -> Math.max(325.0, Math.min(value, 382.0));
            case "dcs" -> Math.max(665.0, Math.min(value, 728.0));
            case "pe" -> Math.max(245.0, Math.min(value, 282.0));
            default -> value;
        };
    }
    private String netZone(NetSpec net) {
        return switch (net.circuitType()) { case "POWER" -> "power"; case "DCS", "FIRE" -> "dcs"; case "PE" -> "pe"; default -> "control"; };
    }
    private int netLabelSlot(String netNumber) {
        if (netNumber == null || netNumber.isBlank()) return 0;
        int value = 0;
        for (int index = 0; index < netNumber.length(); index++) if (Character.isDigit(netNumber.charAt(index))) value = value * 10 + netNumber.charAt(index) - '0';
        return Math.floorMod(value, 4);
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
    private List<String> deviceNameLines(String value) {
        if (value == null || value.isBlank()) return List.of();
        String text = value.trim();
        int maximum = 8;
        if (text.length() <= maximum) return List.of(text);
        int minimumTail = 2;
        int preferred = Math.min(maximum, (text.length() + 1) / 2);
        int split = Math.min(preferred, text.length() - minimumTail);
        if (split < 2) return List.of(text);
        return List.of(text.substring(0, split), text.substring(split));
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
                else if (device.type().startsWith("DCS") || Set.of("OVERLOAD_NO", "SELECTOR_AUX_NO", "RELAY_COIL").contains(device.type())) { x = dcsX; y = 755; dcsX += 200; }
                else { x = controlX; y = 405; controlX += 170; if (controlX > 1320) { controlX = 130; y = 525; } }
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
                    layout.terminals.putIfAbsent(device.tag() + "." + terminal, "SHIELD".equals(terminal) ? new Point(box.centerX(), box.y + box.h) : contactPoint(box, index, count));
                }
            }
            return layout;
        }

        Point terminal(String reference) { return terminals.getOrDefault(reference, externals.get(reference)); }
        private static Point terminalPoint(Box box, String terminal) { if ("IN".equals(terminal) || "U/V/W".equals(terminal)) return new Point(box.x, box.centerY()); if ("PE".equals(terminal)) return new Point(box.centerX(), box.y + box.h); return new Point(box.x + box.w, box.centerY()); }
        private static Point contactPoint(Box box, int index, int total) { return index % 2 == 0 ? new Point(box.x, box.centerY()) : new Point(box.x + box.w, box.centerY()); }
    }
}
