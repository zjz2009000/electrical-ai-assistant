package com.manulife.electrical.service;

import com.manulife.electrical.model.IoList;
import com.manulife.electrical.model.IoPoint;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class IoListCsvService {

    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    public byte[] render(IoList ioList) {
        StringBuilder csv = new StringBuilder("Tag,Type,Description,Source,Destination\r\n");
        for (IoPoint point : ioList.points()) {
            csv.append(value(point.tag())).append(',')
                    .append(value(point.signalType())).append(',')
                    .append(value(point.description())).append(',')
                    .append(value(point.source())).append(',')
                    .append(value(point.destination())).append("\r\n");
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