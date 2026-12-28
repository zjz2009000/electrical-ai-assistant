package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.IoList;
import com.manulife.electrical.model.IoPoint;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DefaultIoListService implements IoListService {

    @Override
    public IoList generate(DrawingSpec spec) {

        List<IoPoint> points = new ArrayList<>();

        int di = 1;
        int doIndex = 1;
        int ai = 1;
        int ao = 1;

        if (Boolean.TRUE.equals(spec.remoteControl())) {
            points.add(new IoPoint(
                    "DO" + doIndex++,
                    "DO",
                    "Remote Start Command",
                    "DCS",
                    spec.loadTag()
            ));

            points.add(new IoPoint(
                    "DO" + doIndex++,
                    "DO",
                    "Remote Stop Command",
                    "DCS",
                    spec.loadTag()
            ));
        }

        if (Boolean.TRUE.equals(spec.runFeedback())) {
            points.add(new IoPoint(
                    "DI" + di++,
                    "DI",
                    "Running Feedback",
                    spec.loadTag(),
                    "DCS"
            ));
        }

        if (Boolean.TRUE.equals(spec.faultFeedback())) {
            points.add(new IoPoint(
                    "DI" + di++,
                    "DI",
                    "Fault Feedback",
                    spec.loadTag(),
                    "DCS"
            ));
        }

        if (Boolean.TRUE.equals(spec.remoteModeFeedback())) {
            points.add(new IoPoint(
                    "DI" + di++,
                    "DI",
                    "Remote Mode Feedback",
                    spec.loadTag(),
                    "DCS"
            ));
        }

        if (spec.startingMethod() != null &&
            spec.startingMethod().name().contains("VFD")) {

            points.add(new IoPoint(
                    "AO" + ao++,
                    "AO",
                    "Frequency Reference 4-20mA",
                    "DCS",
                    "VFD"
            ));

            points.add(new IoPoint(
                    "AI" + ai++,
                    "AI",
                    "Actual Frequency Feedback",
                    "VFD",
                    "DCS"
            ));
        }

        return new IoList(points);
    }
}