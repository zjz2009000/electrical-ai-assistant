package com.manulife.electrical.service;

import com.manulife.electrical.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DxfAnalogShieldGroundingTest {
    @Test
    void shouldGenerateAndRenderSinglePointAnalogShieldGrounding() {
        DrawingSpec parsed = new RequirementParserService().parse("设备编号 F-901，22kW 380V 变频风机，DCS给定4-20mA频率，现场和远程控制。");
        assertThat(parsed.nets()).anySatisfy(net -> {
            assertThat(net.netNumber()).isEqualTo("SH001");
            assertThat(net.circuitType()).isEqualTo("SHIELD");
            assertThat(net.terminals()).containsExactly("AO1.SHIELD", "DCS_EARTH");
        });
        SymbolLibraryService symbols = mock(SymbolLibraryService.class);
        EnterpriseSymbolMappingService mappings = mock(EnterpriseSymbolMappingService.class);
        EnterpriseBlockAssetService assets = mock(EnterpriseBlockAssetService.class);
        when(symbols.get(anyString())).thenReturn(new SymbolDefinition("GEN", "GEN", "GEN", "GEN", 20.0, 12.0, List.of(), List.of()));
        when(mappings.resolveBlockName(anyString(), anyString())).thenReturn("GEN");
        String dxf = new DxfDrawingService(symbols, mappings, assets).render(parsed);
        assertThat(dxf).contains("SH001 ANALOG CABLE SHIELD", "AO1.SHIELD", "DCS_EARTH", "SINGLE-POINT GROUND AT DCS", "FIELD END ISOLATED / UNCONNECTED", "SHIELD", "DASHED");
    }

    @Test
    void shouldNotGenerateShieldForNonAnalogReference() {
        DrawingSpec parsed = new RequirementParserService().parse("设备编号 F-902，22kW 380V 变频风机，采用面板频率设定。");
        assertThat(parsed.nets()).noneMatch(net -> "SHIELD".equals(net.circuitType()));
    }
}