package com.manulife.electrical.service;

import com.manulife.electrical.model.BlockAssetDiagnostics;
import com.manulife.electrical.model.DxfEntityDefinition;
import com.manulife.electrical.model.DxfGroupCode;
import com.manulife.electrical.model.EnterpriseBlockAsset;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class EnterpriseBlockPreviewService {

    private static final Set<String> PREVIEWABLE_TYPES = Set.of("LINE", "ARC", "CIRCLE", "LWPOLYLINE", "TEXT", "MTEXT", "ATTDEF", "SOLID", "TRACE");
    private static final double CANVAS_WIDTH = 1000.0;
    private static final double CANVAS_HEIGHT = 700.0;
    private static final double PADDING = 70.0;

    private final EnterpriseBlockAssetService assetService;

    public EnterpriseBlockPreviewService(EnterpriseBlockAssetService assetService) {
        this.assetService = assetService;
    }

    public BlockAssetDiagnostics diagnostics(String symbolId) {
        EnterpriseBlockAsset asset = requireAsset(symbolId);
        Bounds bounds = bounds(asset.entities());
        Set<String> types = new LinkedHashSet<>();
        Set<String> unsupported = new LinkedHashSet<>();
        Integer previewableCount = 0;
        for (DxfEntityDefinition entity : asset.entities()) {
            types.add(entity.type());
            if (PREVIEWABLE_TYPES.contains(entity.type())) previewableCount++;
            else unsupported.add(entity.type());
        }
        return new BlockAssetDiagnostics(
                asset.symbolId(), asset.blockName(), asset.sourceFile(), asset.entities().size(), previewableCount,
                List.copyOf(types), List.copyOf(unsupported),
                asset.attributes().stream().map(value -> value.tag()).filter(value -> value != null && !value.isBlank()).toList(),
                asset.layers().stream().map(value -> value.name()).toList(),
                bounds.empty ? null : bounds.minX, bounds.empty ? null : bounds.minY,
                bounds.empty ? null : bounds.maxX, bounds.empty ? null : bounds.maxY,
                previewableCount > 0
        );
    }

    public String render(String symbolId) {
        EnterpriseBlockAsset asset = requireAsset(symbolId);
        Bounds bounds = bounds(asset.entities());
        if (bounds.empty) throw new IllegalArgumentException("企业块没有可预览的几何实体：" + symbolId);
        Transform transform = Transform.fit(bounds);
        StringBuilder svg = new StringBuilder();
        svg.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"1000\" height=\"700\" viewBox=\"0 0 1000 700\">");
        svg.append("<style>text{font-family:Arial,'Microsoft YaHei',sans-serif}.entity{stroke:#111827;stroke-width:2;fill:none}.solid{stroke:#111827;fill:#dbeafe}.attribute{fill:#b45309;font-size:18px}.cadtext{fill:#111827;font-size:18px}.grid{stroke:#e5e7eb;stroke-width:1}.meta{fill:#374151;font-size:15px}.border{fill:#fff;stroke:#9ca3af;stroke-width:2}</style>");
        svg.append("<rect class=\"border\" x=\"15\" y=\"15\" width=\"970\" height=\"670\" rx=\"8\"/>");
        grid(svg);
        for (DxfEntityDefinition entity : asset.entities()) svg.append(renderEntity(entity, transform));
        svg.append(text(35, 42, "meta", escape(asset.blockName()) + " | " + escape(asset.symbolId()) + " | " + escape(asset.sourceFile())));
        svg.append(text(35, 665, "meta", "Preview generated from imported ASCII DXF block geometry. Y-axis is converted for browser display."));
        svg.append("</svg>");
        return svg.toString();
    }

    private String renderEntity(DxfEntityDefinition entity, Transform transform) {
        Groups groups = new Groups(entity.groups());
        return switch (entity.type()) {
            case "LINE" -> line(transform.x(groups.number(10, 0)), transform.y(groups.number(20, 0)), transform.x(groups.number(11, 0)), transform.y(groups.number(21, 0)));
            case "CIRCLE" -> circle(transform.x(groups.number(10, 0)), transform.y(groups.number(20, 0)), transform.length(groups.number(40, 0)));
            case "ARC" -> arc(groups, transform);
            case "LWPOLYLINE" -> polyline(groups, transform);
            case "SOLID", "TRACE" -> polygon(groups, transform);
            case "TEXT", "MTEXT" -> cadText(groups, transform, "cadtext");
            case "ATTDEF" -> cadText(groups, transform, "attribute");
            default -> "";
        };
    }

    private String arc(Groups groups, Transform transform) {
        double centerX = groups.number(10, 0);
        double centerY = groups.number(20, 0);
        double radius = groups.number(40, 0);
        double start = Math.toRadians(groups.number(50, 0));
        double end = Math.toRadians(groups.number(51, 360));
        while (end < start) end += Math.PI * 2;
        double startX = transform.x(centerX + radius * Math.cos(start));
        double startY = transform.y(centerY + radius * Math.sin(start));
        double endX = transform.x(centerX + radius * Math.cos(end));
        double endY = transform.y(centerY + radius * Math.sin(end));
        int largeArc = end - start > Math.PI ? 1 : 0;
        return "<path class=\"entity\" d=\"M " + startX + " " + startY + " A " + transform.length(radius) + " " + transform.length(radius) + " 0 " + largeArc + " 0 " + endX + " " + endY + "\"/>";
    }

    private String polyline(Groups groups, Transform transform) {
        List<Double> xs = groups.numbers(10);
        List<Double> ys = groups.numbers(20);
        int count = Math.min(xs.size(), ys.size());
        if (count < 2) return "";
        StringBuilder points = new StringBuilder();
        for (int index = 0; index < count; index++) points.append(transform.x(xs.get(index))).append(',').append(transform.y(ys.get(index))).append(' ');
        boolean closed = (groups.integer(70, 0) & 1) != 0;
        return "<polyline class=\"entity\" points=\"" + points.toString().trim() + "\"" + (closed ? " fill=\"none\"" : "") + "/>";
    }

    private String polygon(Groups groups, Transform transform) {
        StringBuilder points = new StringBuilder();
        for (int code = 10; code <= 13; code++) {
            Double x = groups.optional(code);
            Double y = groups.optional(code + 10);
            if (x != null && y != null) points.append(transform.x(x)).append(',').append(transform.y(y)).append(' ');
        }
        return points.isEmpty() ? "" : "<polygon class=\"solid\" points=\"" + points.toString().trim() + "\"/>";
    }

    private String cadText(Groups groups, Transform transform, String cssClass) {
        String value = groups.first(1, groups.first(3, ""));
        String tag = groups.first(2, "");
        if (!tag.isBlank() && "attribute".equals(cssClass)) value = tag + "=" + value;
        double x = transform.x(groups.number(10, 0));
        double y = transform.y(groups.number(20, 0));
        double angle = -groups.number(50, 0);
        double fontSize = Math.max(13, Math.min(30, transform.length(Math.max(1, groups.number(40, 2.5)))));
        return "<text class=\"" + cssClass + "\" x=\"" + x + "\" y=\"" + y + "\" font-size=\"" + fontSize + "\" transform=\"rotate(" + angle + " " + x + " " + y + ")\">" + escape(value) + "</text>";
    }

    private Bounds bounds(List<DxfEntityDefinition> entities) {
        Bounds bounds = new Bounds();
        for (DxfEntityDefinition entity : entities) {
            Groups groups = new Groups(entity.groups());
            switch (entity.type()) {
                case "LINE" -> { bounds.add(groups.number(10, 0), groups.number(20, 0)); bounds.add(groups.number(11, 0), groups.number(21, 0)); }
                case "CIRCLE", "ARC" -> { double x = groups.number(10, 0), y = groups.number(20, 0), r = groups.number(40, 0); bounds.add(x-r, y-r); bounds.add(x+r, y+r); }
                case "LWPOLYLINE" -> { List<Double> xs = groups.numbers(10), ys = groups.numbers(20); for (int i=0;i<Math.min(xs.size(),ys.size());i++) bounds.add(xs.get(i),ys.get(i)); }
                case "SOLID", "TRACE" -> { for(int code=10;code<=13;code++){Double x=groups.optional(code),y=groups.optional(code+10);if(x!=null&&y!=null)bounds.add(x,y);} }
                case "TEXT", "MTEXT", "ATTDEF" -> bounds.add(groups.number(10, 0), groups.number(20, 0));
                default -> { }
            }
        }
        return bounds;
    }

    private EnterpriseBlockAsset requireAsset(String symbolId) {
        EnterpriseBlockAsset asset = assetService.find(symbolId);
        if (asset == null) throw new IllegalArgumentException("企业块资产不存在：" + symbolId);
        return asset;
    }

    private void grid(StringBuilder svg) {
        for (int x=50;x<=950;x+=50) svg.append("<line class=\"grid\" x1=\"").append(x).append("\" y1=\"55\" x2=\"").append(x).append("\" y2=\"635\"/>");
        for (int y=85;y<=635;y+=50) svg.append("<line class=\"grid\" x1=\"35\" y1=\"").append(y).append("\" x2=\"965\" y2=\"").append(y).append("\"/>");
    }

    private String line(double x1,double y1,double x2,double y2){return "<line class=\"entity\" x1=\""+x1+"\" y1=\""+y1+"\" x2=\""+x2+"\" y2=\""+y2+"\"/>";}
    private String circle(double x,double y,double r){return "<circle class=\"entity\" cx=\""+x+"\" cy=\""+y+"\" r=\""+r+"\"/>";}
    private String text(double x,double y,String css,String value){return "<text class=\""+css+"\" x=\""+x+"\" y=\""+y+"\">"+value+"</text>";}
    private String escape(String value){return value==null?"":value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}

    private static final class Bounds {
        private double minX=Double.POSITIVE_INFINITY,minY=Double.POSITIVE_INFINITY,maxX=Double.NEGATIVE_INFINITY,maxY=Double.NEGATIVE_INFINITY;
        private boolean empty=true;
        private void add(double x,double y){minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);empty=false;}
    }

    private record Transform(double scale,double offsetX,double offsetY,double maxY) {
        private static Transform fit(Bounds b){double width=Math.max(1,b.maxX-b.minX),height=Math.max(1,b.maxY-b.minY);double scale=Math.min((CANVAS_WIDTH-2*PADDING)/width,(CANVAS_HEIGHT-2*PADDING)/height);double offsetX=PADDING-b.minX*scale;double offsetY=PADDING;return new Transform(scale,offsetX,offsetY,b.maxY);}
        private double x(double value){return offsetX+value*scale;}
        private double y(double value){return offsetY+(maxY-value)*scale;}
        private double length(double value){return Math.abs(value*scale);}
    }

    private static final class Groups {
        private final List<DxfGroupCode> groups;
        private Groups(List<DxfGroupCode> groups){this.groups=groups;}
        private String first(int code,String fallback){return groups.stream().filter(g->g.code()==code).map(DxfGroupCode::value).findFirst().orElse(fallback);}
        private double number(int code,double fallback){try{return Double.parseDouble(first(code,String.valueOf(fallback)).trim());}catch(Exception ex){return fallback;}}
        private Double optional(int code){String value=first(code,null);if(value==null)return null;try{return Double.valueOf(value.trim());}catch(Exception ex){return null;}}
        private int integer(int code,int fallback){try{return Integer.parseInt(first(code,String.valueOf(fallback)).trim());}catch(Exception ex){return fallback;}}
        private List<Double> numbers(int code){List<Double> values=new ArrayList<>();for(DxfGroupCode group:groups)if(group.code()==code)try{values.add(Double.valueOf(group.value().trim()));}catch(Exception ignored){}return values;}
    }
}
