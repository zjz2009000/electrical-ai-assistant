package com.manulife.electrical.service;

import com.manulife.electrical.model.FrequencyReferenceType;
import com.manulife.electrical.model.RequirementSpec;
import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.VfdControlMode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequirementSpecValidatorTest {

    private final RequirementSpecValidator validator = new RequirementSpecValidator();

    @Test
    void shouldAcceptValidVfdRequirementSpec() {
        RequirementSpec spec = new RequirementSpec("F-501", "风机电机", 380, 3, 50, 22.0, StartingMethod.VFD, 220,
                true, true, true, true, true, true, true, false, VfdControlMode.TWO_WIRE_MAINTAINED,
                FrequencyReferenceType.ANALOG_4_20_MA, null, "UNCONFIRMED", "UNCONFIRMED");
        assertThat(validator.validate(spec)).isEmpty();
    }

    @Test
    void shouldRejectUnsafeOrUnsupportedValues() {
        RequirementSpec spec = new RequirementSpec("F-502", "风机电机", 1500, 2, 55, -1.0, StartingMethod.DOL, 999,
                true, false, false, false, false, false, false, true, null, null, -5.0, "UNKNOWN", "UNKNOWN");
        assertThat(validator.validate(spec)).hasSizeGreaterThanOrEqualTo(8);
        assertThatThrownBy(() -> validator.requireValid(spec)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("RequirementSpec校验失败");
    }
}
