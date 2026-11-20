package com.manulife.electrical.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.manulife.electrical.model.DxfImportResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class EnterpriseBlockPreviewServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void shouldRenderImportedBlockAsSvgAndReturnDiagnostics() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        EnterpriseBlockAssetService assets = new EnterpriseBlockAssetService(objectMapper, temporaryDirectory.resolve("blocks.json").toString());
        assets.load();
        DxfImportService importer = new DxfImportService();
        DxfImportResult result = importer.parse("test.dxf", sampleDxf().getBytes(StandardCharsets.UTF_8));
        assets.save("IEC_QF_3P", "MCCB_3P", "test.dxf", result);
        EnterpriseBlockPreviewService service = new EnterpriseBlockPreviewService(assets);

        String svg = service.render("IEC_QF_3P");
        assertThat(svg).contains("<svg", "<line", "TAG=QF?");
        assertThat(service.diagnostics("IEC_QF_3P").previewable()).isTrue();
        assertThat(service.diagnostics("IEC_QF_3P").entityTypes()).contains("LINE", "ATTDEF");
    }

    private String sampleDxf() {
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
                E-SYMBOL
                70
                0
                62
                1
                6
                CONTINUOUS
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
                10
                0
                20
                0
                11
                20
                21
                0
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
                -5
                40
                2.5
                0
                ENDBLK
                0
                ENDSEC
                0
                SECTION
                2
                ENTITIES
                0
                ENDSEC
                0
                EOF
                """;
    }
}
