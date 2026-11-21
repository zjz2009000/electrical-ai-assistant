package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.FrequencyReferenceType;
import com.manulife.electrical.model.RequirementParseMetadata;
import com.manulife.electrical.model.RequirementParseResult;
import com.manulife.electrical.model.RequirementProviderType;
import com.manulife.electrical.model.RequirementSpec;
import com.manulife.electrical.model.VfdControlMode;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RuleBasedRequirementProvider implements RequirementProvider {

    private final RequirementParserService requirementParserService;
    private final RequirementSpecValidator validator;

    public RuleBasedRequirementProvider(RequirementParserService requirementParserService, RequirementSpecValidator validator) {
        this.requirementParserService = requirementParserService;
        this.validator = validator;
    }

    @Override
    public RequirementParseResult parse(String requirement) {
        if (requirement == null || requirement.isBlank()) throw new IllegalArgumentException("requirement不能为空。");
        DrawingSpec drawing = requirementParserService.parse(requirement);
        RequirementSpec spec = new RequirementSpec(
                drawing.loadTag(),
                drawing.description(),
                drawing.voltageV(),
                drawing.phases(),
                drawing.frequencyHz(),
                drawing.ratedPowerKw(),
                drawing.startingMethod(),
                drawing.controlVoltageV(),
                drawing.localControl(),
                drawing.remoteControl(),
                drawing.emergencyStop(),
                drawing.runFeedback(),
                drawing.faultFeedback(),
                drawing.remoteModeFeedback(),
                drawing.fireInterlock(),
                drawing.bypassRequired(),
                parseVfdControlMode(drawing),
                parseFrequencyReference(drawing),
                null,
                drawing.remoteControl() ? "UNCONFIRMED" : null,
                drawing.fireInterlock() ? "UNCONFIRMED" : null
        );
        validator.requireValid(spec);
        return new RequirementParseResult(
                spec,
                new RequirementParseMetadata(RequirementProviderType.RULE_BASED, null, false, List.of())
        );
    }

    private VfdControlMode parseVfdControlMode(DrawingSpec drawing) {
        if (drawing.startingMethod() != com.manulife.electrical.model.StartingMethod.VFD) return null;
        return drawing.devices().stream()
                .filter(device -> "VFD".equals(device.type()))
                .map(device -> device.attributes().get("CONTROL_MODE"))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .map(VfdControlMode::valueOf)
                .orElse(VfdControlMode.TWO_WIRE_MAINTAINED);
    }

    private FrequencyReferenceType parseFrequencyReference(DrawingSpec drawing) {
        if (drawing.startingMethod() != com.manulife.electrical.model.StartingMethod.VFD) return null;
        return drawing.devices().stream()
                .filter(device -> "VFD".equals(device.type()))
                .map(device -> device.attributes().get("FREQUENCY_REFERENCE"))
                .filter(value -> value != null && !value.isBlank())
                .findFirst()
                .map(FrequencyReferenceType::valueOf)
                .orElse(FrequencyReferenceType.UNCONFIRMED);
    }
}
