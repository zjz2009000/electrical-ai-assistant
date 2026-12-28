package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PdfDrawingServiceTest {
    private static final String REQUIREMENT = "F-901 380V 22kW VFD motor, local and DCS remote control, no bypass, 4-20mA speed reference, cable shield grounded at DCS side only.";

    @Test
    void shouldRenderOnePageA3LandscapeVectorPdf() throws Exception {
        DrawingSpec spec = new RequirementParserService().parse(REQUIREMENT);
        PdfDrawingService service = new PdfDrawingService(new SvgDrawingService(new SymbolLibraryService()));
        byte[] pdf = service.render(spec);
        assertThat(pdf).startsWith((byte)'%', (byte)'P', (byte)'D', (byte)'F', (byte)'-');
        assertThat(service.fileName(spec)).isEqualTo(spec.drawingNumber() + "-" + spec.revision() + ".pdf");
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertThat(document.getNumberOfPages()).isEqualTo(1);
            var box = document.getPage(0).getMediaBox();
            assertThat(box.getWidth()).isCloseTo(1190.55f, within(1.0f));
            assertThat(box.getHeight()).isCloseTo(841.89f, within(1.0f));
        }
    }

    private static org.assertj.core.data.Offset<Float> within(float value) { return org.assertj.core.data.Offset.offset(value); }
}