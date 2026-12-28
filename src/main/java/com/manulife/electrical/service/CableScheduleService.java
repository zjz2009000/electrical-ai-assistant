package com.manulife.electrical.service;

import com.manulife.electrical.model.CableSchedule;
import com.manulife.electrical.model.CableScheduleEntry;
import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.IoPoint;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class CableScheduleService {

    private final IoListService ioListService;

    public CableScheduleService(IoListService ioListService) {
        this.ioListService = ioListService;
    }

    public CableSchedule generate(DrawingSpec spec) {
        List<IoPoint> points = ioListService.generate(spec).points();
        List<CableScheduleEntry> cables = new ArrayList<>();
        String prefix = safeTag(spec.loadTag());
        Integer sequence = 1;
        for (IoPoint point : points) {
            Boolean analog = "AI".equalsIgnoreCase(point.signalType()) || "AO".equalsIgnoreCase(point.signalType());
            String cableSpecification = analog ? "1P x 1.5 mm2 Shielded" : "2C x 1.5 mm2";
            String grounding = analog ? "DCS/control-panel side single-point grounding; field side insulated" : "N/A";
            cables.add(new CableScheduleEntry(
                    String.format(Locale.ROOT, "CBL-%s-%03d", prefix, sequence++),
                    point.tag(), point.signalType(), point.description(), point.source(), point.destination(),
                    cableSpecification, analog, grounding, analog ? "Instrumentation signal cable" : "Control signal cable"
            ));
        }
        return new CableSchedule(spec.drawingNumber(), spec.revision(), List.copyOf(cables));
    }

    private String safeTag(String value) {
        if (value == null || value.isBlank()) return "DRAWING";
        return value.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }
}