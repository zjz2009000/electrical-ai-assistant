package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

/** PHASE_071_BYPASS_OPEN_QUESTION: bypass circuit is not auto-generated, so a requested bypass must block final drawing. */
class RequirementParserBypassOpenQuestionTest {
    private final RequirementParserService parser = new RequirementParserService();

    @Test void requestedBypassAddsBlockingOpenQuestion() {
        DrawingSpec spec = parser.parse("设备编号 F-931，380V，22kW风机，变频启动，就地控制，需要旁路，频率给定采用4-20mA。");
        assertThat(spec.bypassRequired()).isTrue();
        assertThat(spec.openQuestions()).anyMatch(q -> "bypassRequired".equals(q.field()) && q.severity().name().equals("BLOCKING"));
        assertThat(spec.devices()).extracting("tag").contains("KM_BP");
    }

    @Test void negatedBypassHasNoBypassQuestion() {
        DrawingSpec spec = parser.parse("设备编号 F-932，380V，22kW风机，变频启动，就地控制，不需要旁路，频率给定采用4-20mA。");
        assertThat(spec.bypassRequired()).isFalse();
        assertThat(spec.openQuestions()).noneMatch(q -> "bypassRequired".equals(q.field()));
    }

    @Test void unmentionedBypassHasNoBypassQuestion() {
        DrawingSpec spec = parser.parse("设备编号 P-933，380V，15kW水泵，直接启动，就地控制。");
        assertThat(spec.openQuestions()).noneMatch(q -> "bypassRequired".equals(q.field()));
    }
}
