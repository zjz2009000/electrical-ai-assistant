package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.StartingMethod;
import org.springframework.stereotype.Service;

@Service
public class DxfDrawingService {
    public String render(DrawingSpec s) {
        StringBuilder d = new StringBuilder();
        pair(d, 0, "SECTION"); pair(d, 2, "HEADER"); pair(d, 0, "ENDSEC");
        pair(d, 0, "SECTION"); pair(d, 2, "ENTITIES");
        line(d, 10, 20, 280, 20); rectangle(d, 60, 10, 90, 30); text(d, 68, 18, 4, "QF1");
        line(d, 90, 20, 120, 20); rectangle(d, 120, 10, 155, 30); text(d, 127, 18, 4, s.startingMethod() == StartingMethod.VFD ? "VFD1" : "KM1");
        int x = 155;
        if (s.startingMethod() == StartingMethod.DOL) { line(d, 155, 20, 185, 20); rectangle(d, 185, 10, 220, 30); text(d, 193, 18, 4, "FR1"); x = 220; }
        line(d, x, 20, 245, 20); circle(d, 260, 20, 15); text(d, 253, 18, 4, "M1");
        text(d, 10, 48, 5, ascii(s.drawingNumber() + " " + s.loadTag()));
        text(d, 10, 40, 4, ascii(s.voltageV() + "V " + s.ratedPowerKw() + "kW " + s.startingMethod()));
        pair(d, 0, "ENDSEC"); pair(d, 0, "EOF");
        return d.toString();
    }

    private void line(StringBuilder d, double x1, double y1, double x2, double y2) { pair(d,0,"LINE");pair(d,8,"WIRE");pair(d,10,x1);pair(d,20,y1);pair(d,11,x2);pair(d,21,y2); }
    private void rectangle(StringBuilder d, double x1, double y1, double x2, double y2) { line(d,x1,y1,x2,y1);line(d,x2,y1,x2,y2);line(d,x2,y2,x1,y2);line(d,x1,y2,x1,y1); }
    private void circle(StringBuilder d, double x, double y, double r) { pair(d,0,"CIRCLE");pair(d,8,"DEVICE");pair(d,10,x);pair(d,20,y);pair(d,40,r); }
    private void text(StringBuilder d, double x, double y, double h, String text) { pair(d,0,"TEXT");pair(d,8,"TEXT");pair(d,10,x);pair(d,20,y);pair(d,40,h);pair(d,1,text); }
    private void pair(StringBuilder d, int code, Object value) { d.append(code).append('\n').append(value).append('\n'); }
    private String ascii(String value) { return value.replaceAll("[^\\x20-\\x7E]", "_"); }
}
