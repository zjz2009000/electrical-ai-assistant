package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DxfPowerNetRenderingTest {
    @Test
    void shouldRenderP001ToP004AsThreePhaseTerminalWiring() {
        SymbolLibraryService symbols = mock(SymbolLibraryService.class);
        EnterpriseSymbolMappingService mappings = mock(EnterpriseSymbolMappingService.class);
        EnterpriseBlockAssetService assets = mock(EnterpriseBlockAssetService.class);
        when(symbols.get(anyString())).thenReturn(new SymbolDefinition("GEN", "GEN", "GEN", "GEN", 20.0, 12.0, List.of(), List.of()));
        when(mappings.resolveBlockName(anyString(), anyString())).thenReturn("GEN");
        DrawingSpec spec = new DrawingSpec("MOTOR_VFD_LR", "ENTERPRISE_ELECTRICAL_V1", "ELEC-F-901-001", "F-901", "A3", "P0", "F-901", "fan", 380, 3, 50, 22.0, StartingMethod.VFD, 220, true, false, false, false, false, false, false, false,
            List.of(new DeviceSpec("QF1","IEC_QF_3P","MCCB","SHORT_CIRCUIT_PROTECTION",Map.of()),new DeviceSpec("VFD1","IEC_VFD","VFD","MOTOR_SPEED_CONTROL",Map.of()),new DeviceSpec("XT1","IEC_XT_3P","TERMINAL_BLOCK","MOTOR_TERMINATION",Map.of()),new DeviceSpec("M1","IEC_MOTOR_3P","MOTOR","DRIVEN_LOAD",Map.of())),
            List.of(), List.of(new NetSpec("P001","POWER",List.of("SOURCE.L1","QF1.LINE.L1")),new NetSpec("P002","POWER",List.of("QF1.LOAD.L1","VFD1.R")),new NetSpec("P003","POWER",List.of("VFD1.U","XT1.1")),new NetSpec("P004","POWER",List.of("XT1.1","M1.U1"))), List.of());
        String dxf = new DxfDrawingService(symbols,mappings,assets).render(spec);
        assertThat(dxf).contains("P001-L1","P001-L2","P001-L3","P002-L1","P003-U","P004-1","LINE.L1","LOAD.L1","VFD1.R","VFD1.U","XT1.1","M1.U1","THREE-PHASE TERMINAL WIRING","63 A","ICU BY SC STUDY","22 kW / 380 V").doesNotContain("SOURCE.L1","SOURCE.L2","SOURCE.L3");
    }
}