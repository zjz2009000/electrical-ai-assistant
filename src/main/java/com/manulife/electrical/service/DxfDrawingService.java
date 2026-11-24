package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DxfDrawingService {

    private static final DateTimeFormatter RELEASE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'HKT'");

    private static final Set<String> POWER_TYPES = Set.of("MCCB", "CONTACTOR_MAIN", "OVERLOAD_MAIN", "VFD", "TERMINAL_BLOCK", "MOTOR");
    private static final Set<String> CONTROL_TYPES = Set.of("CONTROL_FUSE", "ESTOP_NC", "PUSHBUTTON_NC", "OVERLOAD_NC", "SELECTOR", "PUSHBUTTON_NO", "RELAY_AUX_NO", "CONTACTOR_AUX_NO", "CONTACTOR_COIL");
    private final SymbolLibraryService symbols;
    private final EnterpriseSymbolMappingService mappings;
    private final EnterpriseBlockAssetService assets;

    public DxfDrawingService(SymbolLibraryService symbols, EnterpriseSymbolMappingService mappings, EnterpriseBlockAssetService assets) {
        this.symbols = symbols; this.mappings = mappings; this.assets = assets;
    }

    public String render(DrawingSpec spec) {
        return render(spec, false, null, null, null);
    }

    public String renderApproved(DrawingSpec spec, String revisionLabel, String approvedBy, OffsetDateTime approvedAt) {
        if (revisionLabel == null || revisionLabel.isBlank()) throw new IllegalArgumentException("批准版修订号不能为空。");
        if (approvedBy == null || approvedBy.isBlank()) throw new IllegalArgumentException("批准人不能为空。");
        if (approvedAt == null) throw new IllegalArgumentException("批准时间不能为空。");
        return render(spec, true, revisionLabel.trim(), approvedBy.trim(), approvedAt);
    }

    private String render(DrawingSpec spec, Boolean approved, String revisionLabel, String approvedBy, OffsetDateTime approvedAt) {
        StringBuilder dxf = new StringBuilder();
        header(dxf); tables(dxf, spec); blocks(dxf, spec);
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "ENTITIES"); rectangle(dxf, 0, 0, 420, 297, "BORDER");
        text(dxf, 10, 283, 5, ascii(spec.drawingNumber() + " " + spec.loadTag()), "TEXT");
        text(dxf, 10, 265, 4, "POWER CIRCUIT", "TEXT");
        if (hasThreePhasePowerNets(spec)) { renderThreePhasePowerNets(dxf, spec); renderProtectiveEarthNet(dxf, spec); }
        else renderSeries(dxf, spec, spec.devices().stream().filter(d -> POWER_TYPES.contains(d.type())).toList(), 25, 225, 52);
        text(dxf, 10, 175, 4, "CONTROL CIRCUIT", "TEXT"); renderControl(dxf, spec, spec.devices().stream().filter(d -> CONTROL_TYPES.contains(d.type())).toList());
        text(dxf, 10, 72, 4, "DCS IO", "TEXT"); renderSeries(dxf, spec, spec.devices().stream().filter(d -> d.type().startsWith("DCS")).toList(), 25, 45, 65);
        renderAnalogNets(dxf, spec);
        renderAnalogShieldGrounding(dxf, spec);
        if (Boolean.TRUE.equals(approved)) {
            titleBlock(dxf, spec, revisionLabel, approvedBy, approvedAt);
        } else {
            previewTitleBlock(dxf, spec); text(dxf, 10, 12, 3, "ENGINEERING PREVIEW - NOT FOR CONSTRUCTION", "TEXT");
        }
        pair(dxf, 0, "ENDSEC"); pair(dxf, 0, "EOF"); return dxf.toString();
    }

    private void header(StringBuilder dxf) { pair(dxf, 0, "SECTION"); pair(dxf, 2, "HEADER"); pair(dxf, 9, "$ACADVER"); pair(dxf, 1, "AC1027"); pair(dxf, 0, "ENDSEC"); }

    private void tables(StringBuilder dxf, DrawingSpec spec) {
        Set<DxfLayerDefinition> layers = new LinkedHashSet<>();
        layers.add(new DxfLayerDefinition("0", 7, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("DEVICE", 7, "CONTINUOUS", false, false));
        layers.add(new DxfLayerDefinition("WIRE", 1, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("PE", 3, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("SHIELD", 4, "DASHED", false, false)); layers.add(new DxfLayerDefinition("NET", 3, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("TERMINAL", 2, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("TEXT", 7, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("BORDER", 7, "CONTINUOUS", false, false)); layers.add(new DxfLayerDefinition("TITLE_BLOCK", 7, "CONTINUOUS", false, false));
        for (DeviceSpec device : spec.devices()) { EnterpriseBlockAsset asset = assets.find(device.symbolId()); if (asset != null) layers.addAll(asset.layers()); }
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "TABLES"); writeLineTypeTable(dxf); pair(dxf, 0, "TABLE"); pair(dxf, 2, "LAYER"); pair(dxf, 70, layers.size());
        for (DxfLayerDefinition layer : layers) { pair(dxf, 0, "LAYER"); pair(dxf, 2, layer.name()); pair(dxf, 70, 0); pair(dxf, 62, layer.colorIndex()); pair(dxf, 6, layer.lineType()); }
        pair(dxf, 0, "ENDTAB"); pair(dxf, 0, "ENDSEC");
    }

    private void writeLineTypeTable(StringBuilder dxf) {
        pair(dxf, 0, "TABLE"); pair(dxf, 2, "LTYPE"); pair(dxf, 70, 2);
        pair(dxf, 0, "LTYPE"); pair(dxf, 2, "CONTINUOUS"); pair(dxf, 70, 0); pair(dxf, 3, "Solid line"); pair(dxf, 72, 65); pair(dxf, 73, 0); pair(dxf, 40, 0.0);
        pair(dxf, 0, "LTYPE"); pair(dxf, 2, "DASHED"); pair(dxf, 70, 0); pair(dxf, 3, "Dashed __ __ __"); pair(dxf, 72, 65); pair(dxf, 73, 2); pair(dxf, 40, 12.0); pair(dxf, 49, 8.0); pair(dxf, 74, 0); pair(dxf, 49, -4.0); pair(dxf, 74, 0);
        pair(dxf, 0, "ENDTAB");
    }
    private void blocks(StringBuilder dxf, DrawingSpec spec) {
        pair(dxf, 0, "SECTION"); pair(dxf, 2, "BLOCKS"); Set<String> written = new LinkedHashSet<>();
        for (DeviceSpec device : spec.devices()) {
            SymbolDefinition symbol = symbols.get(device.symbolId()); String blockName = mappings.resolveBlockName(symbol.id(), symbol.blockName());
            if (!written.add(blockName)) continue; EnterpriseBlockAsset asset = assets.find(symbol.id());
            if (asset != null && blockName.equals(asset.blockName())) writeEnterpriseBlock(dxf, asset); else writePlaceholderBlock(dxf, symbol, blockName);
        }
        pair(dxf, 0, "ENDSEC");
    }

    private void writeEnterpriseBlock(StringBuilder dxf, EnterpriseBlockAsset asset) {
        blockStart(dxf, asset.blockName(), asset.baseX(), asset.baseY());
        for (DxfEntityDefinition entity : asset.entities()) for (DxfGroupCode group : entity.groups()) pair(dxf, group.code(), group.value());
        blockEnd(dxf);
    }

    private void writePlaceholderBlock(StringBuilder dxf, SymbolDefinition symbol, String blockName) {
        blockStart(dxf, blockName, 0, 0);
        if ("IEC_MOTOR_3P".equals(symbol.id())) circle(dxf, symbol.height()/2, 0, symbol.height()/2, "SYMBOL");
        else rectangle(dxf, 0, -symbol.height()/2, symbol.width(), symbol.height()/2, "SYMBOL");
        blockEnd(dxf);
    }

    private void renderProtectiveEarthNet(StringBuilder dxf, DrawingSpec spec) {
        NetSpec earth = spec.nets().stream().filter(net -> "PE".equals(net.netNumber())).findFirst().orElse(null);
        if (earth == null || earth.terminals() == null || earth.terminals().isEmpty()) return;
        double busY = 212.0;
        double sourceX = 45.0, vfdX = 175.0, xtX = 257.0, motorX = 342.0;
        line(dxf, sourceX, busY, motorX, busY, "PE");
        text(dxf, sourceX, busY + 3.0, 2.0, "PE-01 PROTECTIVE EARTH", "TEXT");
        drawEarthDrop(dxf, sourceX, busY, 222.0, "SOURCE.PE");
        drawEarthDrop(dxf, vfdX, busY, 228.0, "VFD1.PE");
        drawEarthDrop(dxf, xtX, busY, 228.0, "XT1.PE");
        drawEarthDrop(dxf, motorX, busY, 228.0, "M1.PE");
        drawEarthSymbol(dxf, sourceX, busY - 1.0);
    }

    private void drawEarthDrop(StringBuilder dxf, double x, double busY, double deviceY, String terminal) {
        line(dxf, x, busY, x, deviceY, "PE");
        circle(dxf, x, deviceY, 0.9, "TERMINAL");
        text(dxf, x + 2.0, busY + 1.0, 1.5, terminal, "TEXT");
    }

    private void drawEarthSymbol(StringBuilder dxf, double x, double y) {
        line(dxf, x, y, x, y - 4.0, "PE");
        line(dxf, x - 4.0, y - 4.0, x + 4.0, y - 4.0, "PE");
        line(dxf, x - 3.0, y - 5.5, x + 3.0, y - 5.5, "PE");
        line(dxf, x - 2.0, y - 7.0, x + 2.0, y - 7.0, "PE");
    }
    private Boolean hasThreePhasePowerNets(DrawingSpec spec) {
        Set<String> numbers = spec.nets().stream().map(NetSpec::netNumber).collect(java.util.stream.Collectors.toSet());
        return numbers.containsAll(Set.of("P001", "P002", "P003", "P004"));
    }
    private void renderThreePhasePowerNets(StringBuilder dxf, DrawingSpec spec) {
        Map<String, NetSpec> power = spec.nets().stream().filter(net -> "P001".equals(net.netNumber()) || "P002".equals(net.netNumber()) || "P003".equals(net.netNumber()) || "P004".equals(net.netNumber())).collect(java.util.stream.Collectors.toMap(NetSpec::netNumber, net -> net));
        if (power.isEmpty()) return;
        double[] phaseY = {252.0, 246.0, 240.0};
        String[] sourcePhase = {"L1", "L2", "L3"};
        String[] vfdInput = {"R", "S", "T"};
        String[] vfdOutput = {"U", "V", "W"};
        String[] motorTerminal = {"U1", "V1", "W1"};
        double sourceX = 25, qfLeft = 80, qfRight = 105, vfdLeft = 155, vfdRight = 195, xtLeft = 245, xtRight = 270, motorX = 330;
        rectangle(dxf, qfLeft, 236, qfRight, 257, "DEVICE");
        rectangle(dxf, vfdLeft, 236, vfdRight, 257, "DEVICE");
        rectangle(dxf, xtLeft, 236, xtRight, 257, "DEVICE");
        text(dxf, qfLeft, 260, 2.4, "QF1", "TEXT");
        text(dxf, qfLeft, 232, 2.2, breakerRating(spec), "TEXT");
        text(dxf, qfLeft, 228, 2.0, "ICU BY SC STUDY", "TEXT");
        text(dxf, vfdLeft, 260, 2.4, "VFD1", "TEXT");
        text(dxf, vfdLeft, 232, 2.2, electricalRating(spec), "TEXT");
        text(dxf, vfdLeft, 228, 2.0, ascii("FREQ REF " + frequencyReference(spec)), "TEXT");
        text(dxf, xtLeft, 260, 2.4, "XT1", "TEXT");
        circle(dxf, motorX + 12, 246, 13, "DEVICE");
        text(dxf, motorX + 7, 260, 2.4, "M1", "TEXT");
        text(dxf, motorX, 228, 2.2, electricalRating(spec), "TEXT");
        for (int index = 0; index < phaseY.length; index++) {
            double y = phaseY[index];
            drawPowerNet(dxf, power.get("P001"), sourceX, y, qfLeft, y, "SOURCE." + sourcePhase[index], "QF1.LINE." + sourcePhase[index]);
            drawPowerNet(dxf, power.get("P002"), qfRight, y, vfdLeft, y, "QF1.LOAD." + sourcePhase[index], "VFD1." + vfdInput[index]);
            drawPowerNet(dxf, power.get("P003"), vfdRight, y, xtLeft, y, "VFD1." + vfdOutput[index], "XT1." + (index + 1));
            drawPowerNet(dxf, power.get("P004"), xtRight, y, motorX, y, "XT1." + (index + 1), "M1." + motorTerminal[index]);
        }
        text(dxf, 25, 222, 2.2, "THREE-PHASE TERMINAL WIRING", "TEXT");
    }

    private void drawPowerNet(StringBuilder dxf, NetSpec net, double x1, double y1, double x2, double y2, String from, String to) {
        if (net == null) return;
        line(dxf, x1, y1, x2, y2, "WIRE");
        circle(dxf, x1, y1, 0.9, "TERMINAL");
        circle(dxf, x2, y2, 0.9, "TERMINAL");
        String phase = terminalPhase(from);
        String wireNumber = phase.isBlank() ? net.netNumber() : net.netNumber() + "-" + phase;
        double middleX = (x1 + x2) / 2.0;
        text(dxf, middleX - 6.0, y1 + 2.2, 1.8, ascii(wireNumber), "TEXT");
        text(dxf, x1 + 1.8, y1 - 3.2, 1.25, ascii(compactTerminalLabel(from)), "TEXT");
        text(dxf, x2 - 15.0, y2 - 3.2, 1.25, ascii(compactTerminalLabel(to)), "TEXT");
    }

    private String terminalPhase(String reference) {
        if (reference == null || reference.isBlank()) return "";
        String terminal = reference.substring(reference.lastIndexOf('.') + 1).toUpperCase();
        if (Set.of("L1", "L2", "L3", "R", "S", "T", "U", "V", "W", "U1", "V1", "W1", "1", "2", "3").contains(terminal)) return terminal;
        return "";
    }

    private String compactTerminalLabel(String reference) {
        if (reference == null || reference.isBlank()) return "";
        String[] parts = reference.split("\\.");
        if (parts.length < 2) return reference;
        String device = parts[0];
        String terminal = parts[parts.length - 1];
        if ("SOURCE".equals(device)) return terminal;
        if ("QF1".equals(device) && parts.length >= 3) return parts[1] + "." + terminal;
        return device + "." + terminal;
    }
    private void renderAnalogShieldGrounding(StringBuilder dxf, DrawingSpec spec) {
        NetSpec shield = spec.nets().stream().filter(net -> "SH001".equals(net.netNumber()) || "SHIELD".equalsIgnoreCase(net.circuitType())).findFirst().orElse(null);
        if (shield == null) return;
        double startX = 28.0;
        double endX = 156.0;
        double shieldY = 34.0;
        line(dxf, startX, shieldY, endX, shieldY, "SHIELD");
        line(dxf, startX, shieldY - 2.0, endX, shieldY - 2.0, "SHIELD");
        line(dxf, startX, shieldY - 2.0, startX, shieldY, "SHIELD");
        line(dxf, endX, shieldY - 2.0, endX, shieldY, "SHIELD");
        text(dxf, startX, shieldY + 3.0, 2.2, "SH001 ANALOG CABLE SHIELD", "SHIELD");
        text(dxf, startX, shieldY - 5.0, 1.8, terminalSummary(shield), "SHIELD");
        double earthX = endX + 8.0;
        line(dxf, endX, shieldY - 1.0, earthX, shieldY - 1.0, "SHIELD");
        line(dxf, earthX, shieldY - 1.0, earthX, shieldY - 5.0, "SHIELD");
        line(dxf, earthX - 4.0, shieldY - 5.0, earthX + 4.0, shieldY - 5.0, "SHIELD");
        line(dxf, earthX - 2.8, shieldY - 7.0, earthX + 2.8, shieldY - 7.0, "SHIELD");
        line(dxf, earthX - 1.4, shieldY - 9.0, earthX + 1.4, shieldY - 9.0, "SHIELD");
        text(dxf, earthX + 6.0, shieldY - 6.0, 2.0, "SINGLE-POINT GROUND AT DCS", "SHIELD");
        text(dxf, earthX + 6.0, shieldY - 9.0, 1.8, "FIELD END ISOLATED / UNCONNECTED", "SHIELD");
    }
    private String terminalSummary(NetSpec net) {
        if (net == null || net.terminals() == null || net.terminals().isEmpty()) return "";
        return String.join(" -> ", net.terminals());
    }
    private void renderAnalogNets(StringBuilder dxf, DrawingSpec spec) {
        Map<String, NetSpec> analog = spec.nets().stream().filter(net -> "A001".equals(net.netNumber()) || "A002".equals(net.netNumber()) || "A003".equals(net.netNumber()) || "A004".equals(net.netNumber())).collect(java.util.stream.Collectors.toMap(NetSpec::netNumber, net -> net));
        if (analog.isEmpty()) return;
        double aoRight = 55, gaLeft = 105, gaRight = 135, vfdLeft = 180, vfdRight = 215;
        double positiveY = 52, negativeY = 40;
        rectangle(dxf, gaLeft, 36, gaRight, 56, "DEVICE");
        text(dxf, gaLeft, 31, 2.5, "GA1", "TEXT");
        text(dxf, gaLeft, 27, 2.2, "ANALOG ISOLATOR", "TEXT");
        rectangle(dxf, vfdLeft, 36, vfdRight, 56, "DEVICE");
        text(dxf, vfdLeft, 60, 2.5, "VFD1", "TEXT");
        text(dxf, vfdLeft, 31, 2.2, "VFD ANALOG TERMINALS", "TEXT");
        text(dxf, vfdLeft + 3, positiveY + 2, 2.0, "AI1", "TEXT");
        text(dxf, vfdLeft + 3, negativeY + 2, 2.0, "ACOM", "TEXT");
        drawAnalogNet(dxf, analog.get("A001"), aoRight, positiveY, gaLeft, positiveY, "AO1.OUT+", "GA1.IN+");
        drawAnalogNet(dxf, analog.get("A002"), aoRight, negativeY, gaLeft, negativeY, "AO1.OUT-", "GA1.IN-");
        drawAnalogNet(dxf, analog.get("A003"), gaRight, positiveY, vfdLeft, positiveY, "GA1.OUT+", "VFD1.AI1");
        drawAnalogNet(dxf, analog.get("A004"), gaRight, negativeY, vfdLeft, negativeY, "GA1.OUT-", "VFD1.ACOM");
    }

    private void drawAnalogNet(StringBuilder dxf, NetSpec net, double x1, double y1, double x2, double y2, String from, String to) {
        if (net == null) return;
        line(dxf, x1, y1, x2, y2, "NET");
        circle(dxf, x1, y1, 1.2, "TERMINAL");
        circle(dxf, x2, y2, 1.2, "TERMINAL");
        double labelX = (x1 + x2) / 2.0 - 6.0;
        text(dxf, labelX, y1 + 2.5, 2.2, ascii(net.netNumber()), "TEXT");
        text(dxf, x1, y1 - 4.0, 1.8, ascii(from), "TEXT");
        text(dxf, x2 - 8.0, y2 - 4.0, 1.8, ascii(to), "TEXT");
    }
    private void renderControl(StringBuilder dxf, DrawingSpec spec, List<DeviceSpec> devices) {
        double startX = 25.0;
        double x = startX;
        double y = 135.0;
        double right = -1.0;
        double minimumGap = 28.0;
        double rowPitch = 48.0;
        double rightLimit = 385.0;
        for (DeviceSpec device : devices) {
            if ("CONTACTOR_AUX_NO".equals(device.type()) && "RUN_FEEDBACK_CONTACT".equals(device.function())) continue;
            SymbolDefinition symbol = symbols.get(device.symbolId());
            double width = Math.max(symbol.width(), 20.0);
            if (x + width > rightLimit && right > 0.0) {
                x = startX;
                y -= rowPitch;
                right = -1.0;
            }
            if (right > 0.0) line(dxf, right, y, x, y, "CONTROL_WIRE");
            insert(dxf, spec, device, symbol, x, y);
            right = x + width;
            x = right + minimumGap;
        }
    }
    private void renderSeries(StringBuilder dxf,DrawingSpec spec,List<DeviceSpec> devices,double startX,double y,double gap){double x=startX,right=-1;for(DeviceSpec device:devices){SymbolDefinition symbol=symbols.get(device.symbolId());if(right>0)line(dxf,right,y,x,y,"WIRE");insert(dxf,spec,device,symbol,x,y);right=x+symbol.width();x=right+gap;}}

    private void insert(StringBuilder dxf, DrawingSpec spec, DeviceSpec device, SymbolDefinition symbol, double x, double y) {
        String blockName = mappings.resolveBlockName(symbol.id(), symbol.blockName()); EnterpriseBlockAsset asset = assets.find(symbol.id());
        pair(dxf,0,"INSERT");pair(dxf,8,"DEVICE");pair(dxf,2,blockName);pair(dxf,10,x);pair(dxf,20,y);
        if(asset!=null&&!asset.attributes().isEmpty()){pair(dxf,66,1);for(DxfAttributeDefinition attribute:asset.attributes())attrib(dxf,attribute,x,y,attributeValue(spec,device,attribute.tag()));pair(dxf,0,"SEQEND");pair(dxf,8,"DEVICE");}
        else text(dxf,x,y-12,2.5,ascii(displayTag(device)),"TEXT");
        renderDeviceAnnotations(dxf, spec, device, symbol, x, y, asset);
    }

    private void renderDeviceAnnotations(StringBuilder dxf, DrawingSpec spec, DeviceSpec device, SymbolDefinition symbol, double x, double y, EnterpriseBlockAsset asset) {
        Set<String> attributeTags = asset == null ? Set.of() : asset.attributes().stream().map(DxfAttributeDefinition::tag).filter(tag -> tag != null).map(String::toUpperCase).collect(java.util.stream.Collectors.toSet());
        Boolean tagAlreadyRendered = asset == null || asset.attributes().isEmpty() || hasDeviceTag(attributeTags);
        double annotationX = x;
        double annotationY = y - Math.max(16.0, symbol.height() / 2.0 + 8.0);
        if ("VFD".equals(device.type())) {
            if (!tagAlreadyRendered) text(dxf, annotationX, annotationY, 2.5, ascii(displayTag(device)), "TEXT");
            text(dxf, annotationX, annotationY - 5, 2.5, ascii(electricalRating(spec)), "TEXT");
            text(dxf, annotationX, annotationY - 10, 2.5, ascii("FREQ REF " + frequencyReference(spec)), "TEXT");
        } else if ("MOTOR".equals(device.type())) {
            if (!tagAlreadyRendered) text(dxf, annotationX, annotationY, 2.5, ascii(displayTag(device)), "TEXT");
            text(dxf, annotationX, annotationY - 5, 2.5, ascii(electricalRating(spec)), "TEXT");
        } else if ("DCS_AO".equals(device.type())) {
            double dcsTextX = x;
            double dcsTextY = y - Math.max(16.0, symbol.height() / 2.0 + 8.0);
            if (!tagAlreadyRendered) text(dxf, dcsTextX, dcsTextY, 2.5, ascii(displayTag(device)), "TEXT");
            text(dxf, dcsTextX, dcsTextY - 5, 2.3, ascii("SPEED REFERENCE " + frequencyReference(spec)), "TEXT");
        } else if ("CONTROL_FUSE".equals(device.type())) {
            text(dxf, annotationX, annotationY - 5, 2.5, ascii("CONTROL SUPPLY " + controlVoltage(spec)), "TEXT");
        } else if ("PUSHBUTTON_NO".equals(device.type()) && "LOCAL_RUN".equals(device.function())) {
            text(dxf, annotationX, annotationY - 5, 2.5, "LOCAL RUN", "TEXT");
            text(dxf, annotationX, annotationY - 10, 2.5, "TO VFD DI1 RUN", "TEXT");
        }
    }

    private String controlVoltage(DrawingSpec spec) {
        return spec.controlVoltageV() == null ? "N/A" : spec.controlVoltageV() + " V";
    }
    private Boolean hasDeviceTag(Set<String> attributeTags) {
        return attributeTags.contains("TAG") || attributeTags.contains("DEVICE_TAG") || attributeTags.contains("EQUIPMENT_TAG") || attributeTags.contains("DEVICE") || attributeTags.contains("TAG_NO");
    }
    private String attributeValue(DrawingSpec spec, DeviceSpec device, String tag) {
        if (tag == null) return "";
        String upper = tag.toUpperCase();
        if ("TAG".equals(upper)) return displayTag(device);
        if ("RATING".equals(upper)) return device.attributes().getOrDefault("RATING", device.attributes().getOrDefault("POWER", derivedRating(spec, device)));
        if ("ICU".equals(upper)) return device.attributes().getOrDefault("ICU", "ICU BY SC STUDY");
        if ("RANGE".equals(upper)) return device.attributes().getOrDefault("RANGE", frequencyReference(spec));
        return device.attributes().getOrDefault(tag, "N/A");
    }

    private String derivedRating(DrawingSpec spec, DeviceSpec device) {
        if ("MCCB".equals(device.type())) return breakerRating(spec);
        if ("VFD".equals(device.type()) || "MOTOR".equals(device.type())) return electricalRating(spec);
        return "N/A";
    }

    private String breakerRating(DrawingSpec spec) {
        if (spec.ratedPowerKw() == null || spec.voltageV() == null || spec.voltageV() <= 0) return "RATING BY DESIGN";
        double motorCurrent = spec.ratedPowerKw() * 1000.0 / (Math.sqrt(3.0) * spec.voltageV() * 0.85 * 0.90);
        double designCurrent = motorCurrent * 1.25;
        int[] standardRatings = {6, 10, 16, 20, 25, 32, 40, 50, 63, 80, 100, 125, 160, 200, 250, 315, 400, 500, 630};
        for (int rating : standardRatings) if (rating >= designCurrent) return rating + " A";
        return "RATING GT 630 A";
    }

    private String electricalRating(DrawingSpec spec) {
        String power = spec.ratedPowerKw() == null ? "POWER N/A" : formatNumber(spec.ratedPowerKw()) + " kW";
        String voltage = spec.voltageV() == null ? "VOLTAGE N/A" : spec.voltageV() + " V";
        return power + " / " + voltage;
    }
    private void attrib(StringBuilder dxf,DxfAttributeDefinition a,double x,double y,String value){pair(dxf,0,"ATTRIB");pair(dxf,8,"DEVICE");pair(dxf,10,x+a.x());pair(dxf,20,y+a.y());pair(dxf,40,a.height()==null||a.height()<=0?2.5:a.height());pair(dxf,1,ascii(value));pair(dxf,2,a.tag());pair(dxf,70,0);}
    private void previewTitleBlock(StringBuilder dxf, DrawingSpec spec) {
        double left = 238, right = 415, bottom = 2, top = 34;
        rectangle(dxf, left, bottom, right, top, "TITLE_BLOCK");
        line(dxf, left, 28, right, 28, "TITLE_BLOCK"); line(dxf, left, 22, right, 22, "TITLE_BLOCK");
        line(dxf, left, 16, right, 16, "TITLE_BLOCK"); line(dxf, left, 10, right, 10, "TITLE_BLOCK");
        text(dxf, 242, 29.5, 2.5, ascii(spec.title()), "TITLE_BLOCK");
        text(dxf, 242, 23.5, 2.2, ascii("DRAWING " + spec.drawingNumber()), "TITLE_BLOCK");
        text(dxf, 242, 17.5, 2.2, ascii("LOAD " + spec.loadTag() + " | TEMPLATE " + spec.templateId()), "TITLE_BLOCK");
        text(dxf, 242, 11.5, 2.2, ascii("REV " + spec.revision() + " | A3 | NTS"), "TITLE_BLOCK");
        text(dxf, 242, 5.0, 2.0, "ELECTRICAL AI ASSISTANT | SHEET 1/1", "TITLE_BLOCK");
    }
    private void titleBlock(StringBuilder dxf, DrawingSpec spec, String revisionLabel, String approvedBy, OffsetDateTime approvedAt) {
        double left = 238, right = 415, bottom = 2, top = 34;
        rectangle(dxf, left, bottom, right, top, "TITLE_BLOCK");
        line(dxf, left, 29, right, 29, "TITLE_BLOCK");
        line(dxf, left, 24, right, 24, "TITLE_BLOCK");
        line(dxf, left, 19, right, 19, "TITLE_BLOCK");
        line(dxf, left, 14, right, 14, "TITLE_BLOCK");
        line(dxf, left, 9, right, 9, "TITLE_BLOCK");
        text(dxf, 242, 30.5, 2.8, "APPROVED FOR RELEASE", "TEXT");
        text(dxf, 242, 25.5, 2.4, ascii("REVISION " + revisionLabel), "TEXT");
        text(dxf, 242, 20.5, 2.4, ascii("APPROVED BY " + approvedBy), "TEXT");
        text(dxf, 242, 15.5, 2.2, ascii("APPROVED AT " + RELEASE_TIME_FORMAT.format(approvedAt)), "TEXT");
        text(dxf, 242, 10.5, 2.2, releaseSummary(spec), "TEXT");
        text(dxf, 242, 4.5, 2.0, controlSummary(spec), "TEXT");
    }
    private String releaseSummary(DrawingSpec spec) {
        String voltage = spec.voltageV() == null ? "VOLTAGE TBD" : spec.voltageV() + " V";
        String power = spec.ratedPowerKw() == null ? "POWER TBD" : formatNumber(spec.ratedPowerKw()) + " kW";
        String method = spec.startingMethod() == null ? "STARTER TBD" : spec.startingMethod().name();
        return ascii(spec.loadTag() + " | " + voltage + " | " + power + " | " + method);
    }

    private String controlSummary(DrawingSpec spec) {
        String control;
        if (Boolean.TRUE.equals(spec.localControl()) && Boolean.TRUE.equals(spec.remoteControl())) control = "LOCAL/REMOTE";
        else if (Boolean.TRUE.equals(spec.localControl())) control = "LOCAL";
        else if (Boolean.TRUE.equals(spec.remoteControl())) control = "REMOTE";
        else control = "UNCONFIRMED";
        String bypass = Boolean.TRUE.equals(spec.bypassRequired()) ? "REQUIRED" : "NONE";
        return ascii("CONTROL " + control + " | BYPASS " + bypass + " | FREQ REF " + frequencyReference(spec));
    }

    private String frequencyReference(DrawingSpec spec) {
        if (spec.devices() == null) return "N/A";
        return spec.devices().stream()
            .filter(device -> "VFD".equals(device.type()) || "DCS_AO".equals(device.type()))
            .map(device -> {
                String reference = device.attributes().get("FREQUENCY_REFERENCE");
                if ("ANALOG_4_20_MA".equals(reference)) return "4-20 mA";
                if ("ANALOG_0_10_V".equals(reference)) return "0-10 V";
                if ("FIELDBUS".equals(reference)) return "FIELDBUS";
                if ("LOCAL_KEYPAD".equals(reference)) return "LOCAL KEYPAD";
                String range = device.attributes().get("RANGE");
                if ("4-20mA".equalsIgnoreCase(range)) return "4-20 mA";
                if ("0-10V".equalsIgnoreCase(range)) return "0-10 V";
                return null;
            })
            .filter(value -> value != null && !value.isBlank())
            .findFirst()
            .orElse(spec.startingMethod() == StartingMethod.VFD ? "UNCONFIRMED" : "N/A");
    }

    private String formatNumber(Double value) {
        if (value == null) return "TBD";
        if (value.doubleValue() == Math.rint(value.doubleValue())) return Long.toString(value.longValue());
        return value.toString();
    }
    private String displayTag(DeviceSpec device) {
        String tag = device.attributes().getOrDefault("DEVICE_TAG", device.tag());
        if ("VFD".equals(device.type()) && tag != null && tag.toUpperCase().startsWith("MFD")) return "VFD" + tag.substring(3);
        return tag;
    }
    private void blockStart(StringBuilder dxf,String name,double x,double y){pair(dxf,0,"BLOCK");pair(dxf,8,"0");pair(dxf,2,name);pair(dxf,70,0);pair(dxf,10,x);pair(dxf,20,y);pair(dxf,30,0);pair(dxf,3,name);pair(dxf,1,"");}
    private void blockEnd(StringBuilder dxf){pair(dxf,0,"ENDBLK");pair(dxf,8,"0");}
    private void rectangle(StringBuilder dxf,double x1,double y1,double x2,double y2,String layer){line(dxf,x1,y1,x2,y1,layer);line(dxf,x2,y1,x2,y2,layer);line(dxf,x2,y2,x1,y2,layer);line(dxf,x1,y2,x1,y1,layer);}
    private void line(StringBuilder dxf,double x1,double y1,double x2,double y2,String layer){pair(dxf,0,"LINE");pair(dxf,8,layer);pair(dxf,10,x1);pair(dxf,20,y1);pair(dxf,11,x2);pair(dxf,21,y2);}
    private void circle(StringBuilder dxf,double x,double y,double r,String layer){pair(dxf,0,"CIRCLE");pair(dxf,8,layer);pair(dxf,10,x);pair(dxf,20,y);pair(dxf,40,r);}
    private void text(StringBuilder dxf,double x,double y,double h,String value,String layer){pair(dxf,0,"TEXT");pair(dxf,8,layer);pair(dxf,10,x);pair(dxf,20,y);pair(dxf,40,h);pair(dxf,1,value);}
    private void pair(StringBuilder dxf,Integer code,Object value){dxf.append(code).append('\n').append(value==null?"":value).append('\n');}
    private String ascii(String value){return value==null?"":value.replaceAll("[^\\x20-\\x7E]","_");}
}
