package com.manulife.electrical.service;

import com.manulife.electrical.model.StartingMethod;
import com.manulife.electrical.model.TemplateDefinition;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TemplateLibraryService {

    private final Map<String, TemplateDefinition> templates;

    public TemplateLibraryService() {
        Map<String, TemplateDefinition> definitions = new LinkedHashMap<>();
        add(definitions, new TemplateDefinition(
                "MOTOR_DOL_LR_V2",
                "电机直接启动-完整就地/远方控制",
                StartingMethod.DOL,
                "A3",
                "ENTERPRISE_A3",
                List.of("IEC_QF_3P", "IEC_KM_MAIN_3P", "IEC_FR_3P", "IEC_MOTOR_3P", "IEC_TERMINAL", "IEC_FUSE", "IEC_ESTOP_NC", "IEC_PB_NC", "IEC_PB_NO", "IEC_SELECTOR_LR", "IEC_FR_NC", "IEC_KM_COIL", "IEC_KM_NO"),
                List.of("IEC_REMOTE_NO", "DCS_DI", "DCS_DO")
        ));
        add(definitions, new TemplateDefinition(
                "MOTOR_VFD_LR",
                "电机变频-就地/远方",
                StartingMethod.VFD,
                "A3",
                "ENTERPRISE_A3",
                List.of("IEC_QF_3P", "IEC_VFD", "IEC_MOTOR_3P", "IEC_TERMINAL"),
                List.of("IEC_KM_COIL", "DCS_DI", "DCS_DO")
        ));
        templates = Collections.unmodifiableMap(definitions);
    }

    public List<TemplateDefinition> findAll() {
        return List.copyOf(templates.values());
    }

    public TemplateDefinition get(String id) {
        TemplateDefinition template = templates.get(id);
        if (template == null) throw new IllegalArgumentException("Unknown template: " + id);
        return template;
    }

    private void add(Map<String, TemplateDefinition> definitions, TemplateDefinition template) {
        definitions.put(template.id(), template);
    }
}
