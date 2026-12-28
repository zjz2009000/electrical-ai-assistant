package com.manulife.electrical.service;

import com.manulife.electrical.model.CableSchedule;
import com.manulife.electrical.model.CableScheduleEntry;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class CableScheduleCsvService {

    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    public byte[] render(CableSchedule schedule) {
        StringBuilder csv = new StringBuilder("Cable Tag,Signal Tag,Signal Type,Service,Source,Destination,Cable Specification,Shielded,Shield Grounding,Remarks\r\n");
        for (CableScheduleEntry cable : schedule.cables()) {
            csv.append(value(cable.cableTag())).append(',')
                    .append(value(cable.signalTag())).append(',')
                    .append(value(cable.signalType())).append(',')
                    .append(value(cable.service())).append(',')
                    .append(value(cable.source())).append(',')
                    .append(value(cable.destination())).append(',')
                    .append(value(cable.cableSpecification())).append(',')
                    .append(value(Boolean.TRUE.equals(cable.shielded()) ? "Yes" : "No")).append(',')
                    .append(value(cable.shieldGrounding())).append(',')
                    .append(value(cable.remarks())).append("\r\n");
        }
        byte[] content = csv.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[UTF8_BOM.length + content.length];
        System.arraycopy(UTF8_BOM, 0, result, 0, UTF8_BOM.length);
        System.arraycopy(content, 0, result, UTF8_BOM.length, content.length);
        return result;
    }

    private String value(String value) {
        String safe = value == null ? "" : value;
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}