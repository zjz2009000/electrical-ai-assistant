package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DxfAnalogNetRenderingTest {
    @Test
    void shouldRenderA001ToA004WithTerminalReferences() {
        SymbolLibraryService symbols = mock(SymbolLibraryService.class);
        EnterpriseSymbolMappingService mappings = mock(EnterpriseSymbolMappingService.class);
        EnterpriseBlockAssetService assets = mock(EnterpriseBlockAssetService.class);
        when(symbols.get(anyString())).thenReturn(new SymbolDefinition("GEN", "GEN", "GEN", "GEN", 20.0, 12.0, List.of(), List.of()));
        when(mappings.resolveBlockName(anyString(), anyString())).thenReturn("GEN");
        DrawingSpec spec = new DrawingSpec("MOTOR_VFD_LR", "ENTERPRISE_ELECTRICAL_V1", "ELEC-F-901-001", "F-901", "A3", "P0", "F-901", "fan", 380, 3, 50, 22.0, StartingMethod.VFD, 220, true, false, false, false, false, false, false, false,
            List.of(new DeviceSpec("AO1","DCS_AO","DCS_AO","SPEED_REFERENCE", Map.of("RANGE","4-20mA")), new DeviceSpec("GA1","IEC_ANALOG_ISOLATOR","ANALOG_ISOLATOR","SPEED_REFERENCE_ISOLATION",Map.of()), new DeviceSpec("VFD1","IEC_VFD","VFD","MOTOR_SPEED_CONTROL",Map.of("FREQUENCY_REFERENCE","ANALOG_4_20_MA"))),
            List.of(), List.of(new NetSpec("A001","DCS",List.of("AO1.OUT+","GA1.IN+")),new NetSpec("A002","DCS",List.of("AO1.OUT-","GA1.IN-")),new NetSpec("A003","DCS",List.of("GA1.OUT+","VFD1.AI1")),new NetSpec("A004","DCS",List.of("GA1.OUT-","VFD1.ACOM"))), List.of());
        String dxf = new DxfDrawingService(symbols,mappings,assets).render(spec);
        assertThat(dxf).contains("A001","A002","A003","A004","AO1.OUT+","GA1.IN+","GA1.OUT-","VFD1.AI1","VFD1.ACOM","ANALOG ISOLATOR","VFD ANALOG TERMINALS","AI1","ACOM").doesNotContain("TO VFD AI1 / ACM");
    }
}