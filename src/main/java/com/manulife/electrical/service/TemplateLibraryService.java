package com.manulife.electrical.service;
import com.manulife.electrical.model.*; import org.springframework.stereotype.Service; import java.util.*;
@Service public class TemplateLibraryService {
  private final Map<String,TemplateDefinition> templates;
  public TemplateLibraryService(){Map<String,TemplateDefinition> m=new LinkedHashMap<>();
    add(m,new TemplateDefinition("MOTOR_DOL_LR","电机直接启动-就地/远程",StartingMethod.DOL,"A3","ENTERPRISE_A3",List.of("IEC_QF_3P","IEC_KM_COIL","IEC_KM_NO","IEC_FR_3P","IEC_MOTOR_3P","IEC_TERMINAL"),List.of("DCS_DI","DCS_DO")));
    add(m,new TemplateDefinition("MOTOR_VFD_LR","电机变频-就地/远程",StartingMethod.VFD,"A3","ENTERPRISE_A3",List.of("IEC_QF_3P","IEC_VFD","IEC_MOTOR_3P","IEC_TERMINAL"),List.of("IEC_KM_COIL","DCS_DI","DCS_DO")));
    templates=Collections.unmodifiableMap(m);}
  private void add(Map<String,TemplateDefinition> m,TemplateDefinition t){m.put(t.id(),t);} public List<TemplateDefinition> findAll(){return List.copyOf(templates.values());} public TemplateDefinition get(String id){TemplateDefinition t=templates.get(id);if(t==null)throw new IllegalArgumentException("Unknown template: "+id);return t;}
}
