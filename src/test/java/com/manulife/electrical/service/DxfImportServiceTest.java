package com.manulife.electrical.service;

import com.manulife.electrical.model.DxfImportResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DxfImportServiceTest {

    private DxfImportService service;

    @BeforeEach
    void setUp() { service = new DxfImportService(); }

    @Test
    void shouldExtractLayersBlocksAttributesAndInserts() {
        DxfImportResult result = service.parse("sample.dxf", sample().getBytes(StandardCharsets.UTF_8));
        assertThat(result.dxfVersion()).isEqualTo("AC1027");
        assertThat(result.layers()).extracting("name").contains("0", "E-SYMBOL");
        assertThat(result.blocks()).extracting("name").contains("MCCB_3P", "TITLE_A3");
        assertThat(result.blocks().stream().filter(block -> "MCCB_3P".equals(block.name())).findFirst().orElseThrow().attributes()).extracting("tag").contains("TAG", "RATING");
        assertThat(result.inserts()).hasSize(1);
        assertThat(result.candidateTitleBlocks()).contains("TITLE_A3");
    }

    @Test
    void shouldRejectBinaryDxf() {
        assertThatThrownBy(() -> service.parse("binary.dxf", "AutoCAD Binary DXF".getBytes(StandardCharsets.ISO_8859_1))).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("ASCII DXF");
    }

    private String sample() {
        return """
                0
                SECTION
                2
                HEADER
                9
                $ACADVER
                1
                AC1027
                0
                ENDSEC
                0
                SECTION
                2
                TABLES
                0
                LAYER
                2
                0
                70
                0
                62
                7
                6
                CONTINUOUS
                0
                LAYER
                2
                E-SYMBOL
                70
                0
                62
                1
                6
                CONTINUOUS
                0
                STYLE
                2
                STANDARD
                0
                ENDSEC
                0
                SECTION
                2
                BLOCKS
                0
                BLOCK
                2
                MCCB_3P
                10
                0
                20
                0
                0
                LINE
                8
                E-SYMBOL
                0
                ATTDEF
                8
                E-SYMBOL
                2
                TAG
                3
                Device tag
                1
                QF?
                10
                0
                20
                0
                40
                2.5
                0
                ATTDEF
                8
                E-SYMBOL
                2
                RATING
                3
                Rating
                1
                TBD
                10
                0
                20
                -5
                40
                2.5
                0
                ENDBLK
                0
                BLOCK
                2
                TITLE_A3
                10
                0
                20
                0
                0
                ATTDEF
                2
                DRAWING_NO
                3
                Drawing number
                1
                TBD
                0
                ENDBLK
                0
                ENDSEC
                0
                SECTION
                2
                ENTITIES
                0
                INSERT
                2
                MCCB_3P
                8
                E-SYMBOL
                10
                100
                20
                50
                50
                0
                41
                1
                42
                1
                0
                ENDSEC
                0
                EOF
                """;
    }
}
