package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DrawingLayoutRenderingTest {
    private static final String REQUIREMENT = "设备编号 F-901，380V、22kW风机变频控制回路，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA，模拟量电缆屏蔽层在控制柜侧单点接地，现场侧绝缘悬空。";

    @Test
    void svgShouldUseLayeredCenteredLabelsAndMinimumDevicePitch() {
        DrawingSpec spec = new RequirementParserService().parse(REQUIREMENT);
        String svg = new SvgDrawingService(new SymbolLibraryService()).render(spec);
        assertThat(svg)
                .contains("device-tag", "device-name", "net-label", "net-label-middle", "net-label-attached", "net-label-collision-safe", "net-label-occupancy-safe", "net-label-zone-power", "net-label-zone-control", "net-label-zone-dcs", "text-anchor:middle")
                .contains("x=\"130.0\" y=\"405.0\"", "x=\"300.0\" y=\"405.0\"", "x=\"470.0\" y=\"405.0\"")
                .contains("shield-network", "SH001", "DCS_EARTH", "net-group")
                .doesNotContain(">A00404<");
    }

    @Test
    void dxfShouldPreserveControlAndShieldSemanticsAfterLayoutChange() {
        DrawingSpec spec = new RequirementParserService().parse(REQUIREMENT);
        DxfDrawingService service = new DxfDrawingService(new SymbolLibraryService(), mock(EnterpriseSymbolMappingService.class), mock(EnterpriseBlockAssetService.class));
        String dxf = service.render(spec);
        assertThat(dxf)
                .contains("CONTROL CIRCUIT", "FU1", "SA1", "SB1", "KA1")
                .contains("SH001 ANALOG CABLE SHIELD", "DCS_EARTH", "SINGLE-POINT GROUND AT DCS")
                .contains("PE-01 PROTECTIVE EARTH");
    }
}