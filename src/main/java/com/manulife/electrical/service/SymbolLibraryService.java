package com.manulife.electrical.service;
import com.manulife.electrical.model.SymbolDefinition;
import org.springframework.stereotype.Service;
import java.util.*;
@Service public class SymbolLibraryService {
  private final Map<String,SymbolDefinition> symbols;
  public SymbolLibraryService() { Map<String,SymbolDefinition> m=new LinkedHashMap<>();
    add(m,new SymbolDefinition("IEC_QF_3P","QF_3P","三极断路器","PROTECTION",24.0,18.0,List.of("1","2","3","4","5","6"),List.of("TAG","RATING","ICU")));
    add(m,new SymbolDefinition("IEC_KM_COIL","KM_COIL","接触器线圈","CONTROL",22.0,12.0,List.of("A1","A2"),List.of("TAG","COIL_VOLTAGE")));
    add(m,new SymbolDefinition("IEC_KM_NO","KM_NO","常开辅助触点","CONTROL",18.0,10.0,List.of("13","14"),List.of("TAG","CROSS_REF")));
    add(m,new SymbolDefinition("IEC_FR_3P","FR_3P","热继电器","PROTECTION",24.0,18.0,List.of("1","2","3","4","5","6","95","96"),List.of("TAG","SETTING")));
    add(m,new SymbolDefinition("IEC_MOTOR_3P","MOTOR_3P","三相电机","LOAD",24.0,24.0,List.of("U","V","W","PE"),List.of("TAG","POWER","VOLTAGE")));
    add(m,new SymbolDefinition("IEC_VFD","VFD","变频器","DRIVE",34.0,28.0,List.of("R","S","T","U","V","W","DI1","DI2","RO1"),List.of("TAG","POWER","MODEL")));
    add(m,new SymbolDefinition("IEC_TERMINAL","TERMINAL","端子","TERMINAL",8.0,8.0,List.of("1","2"),List.of("TAG","NUMBER")));
    add(m,new SymbolDefinition("DCS_DI","DCS_DI","DCS数字量输入","DCS",26.0,12.0,List.of("IN","COM"),List.of("TAG","CHANNEL","SIGNAL")));
    add(m,new SymbolDefinition("DCS_DO","DCS_DO","DCS数字量输出","DCS",26.0,12.0,List.of("OUT","COM"),List.of("TAG","CHANNEL","SIGNAL")));
    symbols=Collections.unmodifiableMap(m); }
  private void add(Map<String,SymbolDefinition> m,SymbolDefinition s){m.put(s.id(),s);} public List<SymbolDefinition> findAll(){return List.copyOf(symbols.values());} public SymbolDefinition get(String id){SymbolDefinition s=symbols.get(id);if(s==null)throw new IllegalArgumentException("Unknown symbol: "+id);return s;}
}
