package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import com.manulife.electrical.model.StartingMethod;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DxfDrawingServiceReleaseMetadataTest {
    private final DxfDrawingService service = new DxfDrawingService(
        mock(SymbolLibraryService.class),
        mock(EnterpriseSymbolMappingService.class),
        mock(EnterpriseBlockAssetService.class)
    );

    @Test
    void previewShouldKeepEngineeringPreviewWatermark() {
        String dxf = service.render(spec());
        assertThat(dxf).contains("ENGINEERING PREVIEW - NOT FOR CONSTRUCTION");
        assertThat(dxf).doesNotContain("APPROVED FOR RELEASE", "APPROVED BY");
    }

    @Test
    void approvedDxfShouldContainReleaseMetadataAndExcludePreviewWatermark() {
        OffsetDateTime approvedAt = OffsetDateTime.of(2026, 11, 23, 15, 33, 0, 0, ZoneOffset.ofHours(8));
        String dxf = service.renderApproved(spec(), "P4", "Reviewer A", approvedAt);
        assertThat(dxf).contains(
            "APPROVED FOR RELEASE",
            "REVISION P4",
            "APPROVED BY Reviewer A",
            "APPROVED AT 2026-11-23 15:33 HKT",
            "F-901 | 380 V | 22 kW | VFD",
            "CONTROL LOCAL | BYPASS NONE | FREQ REF UNCONFIRMED"
        );
        assertThat(dxf).doesNotContain("ENGINEERING PREVIEW - NOT FOR CONSTRUCTION");
    }

    private DrawingSpec spec() {
        return new DrawingSpec(
            "MOTOR_VFD_LR", "ENTERPRISE_ELECTRICAL_V1", "ELEC-F-901-001", "F-901 Motor Control",
            "A3", "P0", "F-901", "Supply fan", 380, 3, 50, 22.0, StartingMethod.VFD, 220,
            true, false, false, false, false, false, false, false,
            List.of(), List.of(), List.of(), List.of()
        );
    }
}