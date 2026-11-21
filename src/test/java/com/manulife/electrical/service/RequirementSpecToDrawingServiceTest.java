package com.manulife.electrical.service;

import com.manulife.electrical.model.FrequencyReferenceType;
import com.manulife.electrical.model.RequirementSpec;
import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.VfdControlMode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementSpecToDrawingServiceTest {

    private final RequirementSpecToDrawingService service = new RequirementSpecToDrawingService(
            new RequirementParserService(), new RequirementSpecValidator());

    @Test
    void shouldConvertControlledSpecToDeterministicDrawing() {
        RequirementSpec spec = new RequirementSpec("F-701", "排烟风机电机", 380, 3, 50, 22.0, StartingMethod.VFD, 220,
                true, true, true, true, true, true, true, false, VfdControlMode.TWO_WIRE_MAINTAINED,
                FrequencyReferenceType.ANALOG_4_20_MA, null, "UNCONFIRMED", "UNCONFIRMED");
        var drawing = service.convert(spec);
        assertThat(drawing.loadTag()).isEqualTo("F-701");
        assertThat(drawing.startingMethod()).isEqualTo(StartingMethod.VFD);
        assertThat(drawing.bypassRequired()).isFalse();
        assertThat(drawing.devices()).extracting("tag").contains("VFD1", "KF1_COIL", "AO1", "GA1").doesNotContain("KM_BP");
        assertThat(drawing.nets()).extracting("netNumber").contains("F001", "A001", "A004");
    }
}
