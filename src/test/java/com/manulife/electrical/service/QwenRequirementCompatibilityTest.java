package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.manulife.electrical.model.RequirementSpec;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.LinkedHashMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Offline contract fixtures, NOT live Qwen semantic-accuracy tests. */
class QwenRequirementCompatibilityTest {
    private final ObjectMapper strict = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS);

    private RequirementSpec parse(Map<String, Object> changes) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (var component : RequirementSpec.class.getRecordComponents()) fields.put(component.getName(), null);
        fields.putAll(changes);
        return strict.readValue(strict.writeValueAsString(fields), RequirementSpec.class);
    }

    @Test void vfdLocalControl() throws Exception {
        var spec = parse(Map.of("loadTag", "F-901", "voltageV", 380, "ratedPowerKw", 22.0, "startingMethod", "VFD", "localControl", true));
        assertThat(spec.loadTag()).isEqualTo("F-901");
        assertThat(spec.startingMethod().name()).isEqualTo("VFD");
        assertThat(spec.localControl()).isTrue();
    }
    @Test void bypassNegationFixture() throws Exception {
        assertThat(parse(Map.of("bypassRequired", false)).bypassRequired()).isFalse();
    }
    @Test void bypassRequiredFixture() throws Exception {
        assertThat(parse(Map.of("bypassRequired", true)).bypassRequired()).isTrue();
    }
    @Test void analog420Fixture() throws Exception {
        assertThat(parse(Map.of("frequencyReferenceType", "ANALOG_4_20_MA")).frequencyReferenceType().name()).isEqualTo("ANALOG_4_20_MA");
    }
    @Test void analog010Fixture() throws Exception {
        assertThat(parse(Map.of("frequencyReferenceType", "ANALOG_0_10_V")).frequencyReferenceType().name()).isEqualTo("ANALOG_0_10_V");
    }
    @Test void dryContactFixture() throws Exception {
        assertThat(parse(Map.of("dcsIoType", "DRY_CONTACT")).dcsIoType()).isEqualTo("DRY_CONTACT");
    }
    @Test void wetContactFixture() throws Exception {
        assertThat(parse(Map.of("dcsIoType", "WET_CONTACT_24VDC")).dcsIoType()).isEqualTo("WET_CONTACT_24VDC");
    }
    @Test void normalFireStopFixture() throws Exception {
        assertThat(parse(Map.of("fireInterlockType", "NORMAL_DI")).fireInterlockType()).isEqualTo("NORMAL_DI");
    }
    @Test void explicitStoFixture() throws Exception {
        assertThat(parse(Map.of("fireInterlockType", "STO")).fireInterlockType()).isEqualTo("STO");
    }
    @Test void unknownShortCircuitAndDcsRemainNull() throws Exception {
        var spec = parse(Map.of("loadTag", "F-902"));
        assertThat(spec.shortCircuitCurrentKa()).isNull();
        assertThat(spec.dcsIoType()).isNull();
        assertThat(spec.fireInterlockType()).isNull();
        assertThat(spec.controlVoltageV()).isNull();
    }
    @Test void unknownEquipmentIdIsRejected() {
        assertThatThrownBy(() -> parse(Map.of("equipmentId", "F-901")))
                .isInstanceOf(UnrecognizedPropertyException.class);
    }
    @Test void numericEnumIsRejected() {
        assertThatThrownBy(() -> parse(Map.of("startingMethod", 1)))
                .isInstanceOf(com.fasterxml.jackson.databind.JsonMappingException.class);
    }
}