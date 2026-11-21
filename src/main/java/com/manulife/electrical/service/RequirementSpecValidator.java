package com.manulife.electrical.service;

import com.manulife.electrical.model.RequirementSpec;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class RequirementSpecValidator {

    private static final Set<Integer> SUPPORTED_PHASES = Set.of(1, 3);
    private static final Set<Integer> SUPPORTED_FREQUENCIES = Set.of(50, 60);
    private static final Set<Integer> COMMON_CONTROL_VOLTAGES = Set.of(24, 48, 110, 220, 230);
    private static final Set<String> SUPPORTED_DCS_IO_TYPES = Set.of("DRY_CONTACT", "WET_CONTACT_24VDC", "UNCONFIRMED");
    private static final Set<String> SUPPORTED_FIRE_TYPES = Set.of("NORMAL_DI", "STO", "UNCONFIRMED");

    public List<String> validate(RequirementSpec spec) {
        List<String> issues = new ArrayList<>();
        if (spec == null) return List.of("requirementSpec不能为空。");
        if (spec.loadTag() == null || spec.loadTag().isBlank()) issues.add("loadTag不能为空。");
        if (spec.voltageV() != null && (spec.voltageV() < 1 || spec.voltageV() > 1000)) issues.add("voltageV必须在1至1000之间。");
        if (spec.phases() != null && !SUPPORTED_PHASES.contains(spec.phases())) issues.add("phases只支持1或3。");
        if (spec.frequencyHz() != null && !SUPPORTED_FREQUENCIES.contains(spec.frequencyHz())) issues.add("frequencyHz只支持50或60。");
        if (spec.ratedPowerKw() != null && spec.ratedPowerKw() <= 0) issues.add("ratedPowerKw必须大于0。");
        if (spec.controlVoltageV() != null && !COMMON_CONTROL_VOLTAGES.contains(spec.controlVoltageV())) issues.add("controlVoltageV不是受支持的常用控制电压。");
        if (spec.shortCircuitCurrentKa() != null && spec.shortCircuitCurrentKa() <= 0) issues.add("shortCircuitCurrentKa必须大于0。");
        if (spec.dcsIoType() != null && !SUPPORTED_DCS_IO_TYPES.contains(spec.dcsIoType())) issues.add("dcsIoType不是受支持的枚举值。");
        if (spec.fireInterlockType() != null && !SUPPORTED_FIRE_TYPES.contains(spec.fireInterlockType())) issues.add("fireInterlockType不是受支持的枚举值。");
        if (Boolean.TRUE.equals(spec.bypassRequired()) && spec.startingMethod() != com.manulife.electrical.model.StartingMethod.VFD) issues.add("只有VFD启动方式允许配置旁路。");
        return List.copyOf(issues);
    }

    public RequirementSpec requireValid(RequirementSpec spec) {
        List<String> issues = validate(spec);
        if (!issues.isEmpty()) throw new IllegalArgumentException("RequirementSpec校验失败：" + String.join("; ", issues));
        return spec;
    }
}
