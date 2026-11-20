package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class BypassRequirementParsingTest {

    private final RequirementParserService parser = new RequirementParserService();

    @ParameterizedTest
    @ValueSource(strings = {
            "不要旁路",
            "不需要旁路",
            "无需旁路",
            "无旁路",
            "取消旁路",
            "不设旁路",
            "不设置旁路",
            "不配置旁路",
            "不带旁路"
    })
    void shouldNotCreateBypassWhenRequirementNegatesBypass(String phrase) {
        DrawingSpec spec = parser.parse("设备编号 F-401，380V、22kW风机变频控制回路，现场控制，" + phrase + "。");

        assertThat(spec.bypassRequired()).isFalse();
        assertThat(spec.devices()).extracting("tag").doesNotContain("KM_BP");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "需要旁路",
            "配置工频旁路",
            "带旁路接触器",
            "设置旁路",
            "变频器故障时切换旁路"
    })
    void shouldCreateBypassWhenExplicitlyRequired(String phrase) {
        DrawingSpec spec = parser.parse("设备编号 F-402，380V、22kW风机变频控制回路，现场控制，" + phrase + "。");

        assertThat(spec.bypassRequired()).isTrue();
        assertThat(spec.devices()).extracting("tag").contains("KM_BP");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "旁路状态反馈",
            "旁路方案待确认",
            "预留旁路讨论"
    })
    void shouldNotCreateBypassForAmbiguousMention(String phrase) {
        DrawingSpec spec = parser.parse("设备编号 F-403，380V、22kW风机变频控制回路，现场控制，" + phrase + "。");

        assertThat(spec.bypassRequired()).isFalse();
        assertThat(spec.devices()).extracting("tag").doesNotContain("KM_BP");
    }
}
