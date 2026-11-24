package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DrawingSheetExportTest {
    private static final String REQUIREMENT = "F-901 380V 22kW VFD motor, local and DCS remote control, no bypass, 4-20mA speed reference, cable shield grounded at DCS side only.";
    @Test
    void svgShouldRenderA3LandscapeSheetAndStandardTitleBlock() {
        DrawingSpec spec = new RequirementParserService().parse(REQUIREMENT);
        String svg = new SvgDrawingService(new SymbolLibraryService()).render(spec);
        assertThat(svg).contains("width=\"420mm\"", "height=\"297mm\"", "viewBox=\"0 0 1680 1188\"")
                .contains("@page{size:A3 landscape", "sheet-border", "a3-title-block", "DRAWING TITLE", "DRAWING NUMBER", "LOAD TAG", "TEMPLATE", "REVISION", "A3 / NTS", "Electrical AI Assistant", "SHEET", "1 / 1")
                .contains(spec.drawingNumber(), spec.title(), spec.loadTag(), spec.templateId(), spec.revision());
    }
    @Test
    void dxfShouldRenderA3BorderLayersAndPreviewTitleBlock() {
        DrawingSpec spec = new RequirementParserService().parse(REQUIREMENT);
        DxfDrawingService service = new DxfDrawingService(new SymbolLibraryService(), mock(EnterpriseSymbolMappingService.class), mock(EnterpriseBlockAssetService.class));
        String dxf = service.render(spec);
        assertThat(dxf).contains("BORDER", "TITLE_BLOCK", "DRAWING " + spec.drawingNumber(), "LOAD " + spec.loadTag(), "REV " + spec.revision() + " | A3 | NTS", "SHEET 1/1")
                .contains("ENGINEERING PREVIEW - NOT FOR CONSTRUCTION");
    }
}