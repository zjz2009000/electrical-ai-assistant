package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class SvgShieldGroundingRenderingTest {
    @Test
    void shouldRenderShieldAsDedicatedDashedSinglePointGround() {
        DrawingSpec spec = new RequirementParserService().parse("设备编号 F-901，380V、22kW风机变频控制回路，现场和DCS远程控制，不需要旁路，频率给定采用4-20mA，模拟量电缆屏蔽层在控制柜侧单点接地，现场侧绝缘悬空。");
        String svg = new SvgDrawingService(new SymbolLibraryService()).render(spec);
        assertThat(svg)
                .contains("shield-network", "wire shield", "stroke-dasharray:10 6", "shield-earth", "SH001", "DCS_EARTH", "DCS SIDE SINGLE-POINT GROUND", "FIELD END: ISOLATED / UNCONNECTED")
                .doesNotContain("FIELD_SHIELD_OPEN");
    }
}