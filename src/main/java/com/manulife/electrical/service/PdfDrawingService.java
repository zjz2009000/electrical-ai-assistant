package com.manulife.electrical.service;

import com.manulife.electrical.model.DrawingSpec;
import org.apache.batik.transcoder.TranscoderException;
import org.apache.batik.transcoder.TranscoderInput;
import org.apache.batik.transcoder.TranscoderOutput;
import org.apache.fop.svg.PDFTranscoder;
import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.io.StringReader;

@Service
public class PdfDrawingService {
    static final float A3_LANDSCAPE_WIDTH_PT = 1190.5512f;
    static final float A3_LANDSCAPE_HEIGHT_PT = 841.8898f;
    static final float CSS_PX_PER_POINT = 96.0f / 72.0f;
    static final float A3_LANDSCAPE_WIDTH_PX = A3_LANDSCAPE_WIDTH_PT * CSS_PX_PER_POINT;
    static final float A3_LANDSCAPE_HEIGHT_PX = A3_LANDSCAPE_HEIGHT_PT * CSS_PX_PER_POINT;
    private final SvgDrawingService svg;

    public PdfDrawingService(SvgDrawingService svg) { this.svg = svg; }

    public byte[] render(DrawingSpec spec) {
        if (spec == null) throw new IllegalArgumentException("DrawingSpec is required.");
        String source = svg.render(spec);
        PDFTranscoder transcoder = new PDFTranscoder();
        // Batik KEY_WIDTH/KEY_HEIGHT use CSS pixels. FOP converts CSS pixels to PDF points at 72/96.
        transcoder.addTranscodingHint(PDFTranscoder.KEY_WIDTH, A3_LANDSCAPE_WIDTH_PX);
        transcoder.addTranscodingHint(PDFTranscoder.KEY_HEIGHT, A3_LANDSCAPE_HEIGHT_PX);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            transcoder.transcode(new TranscoderInput(new StringReader(source)), new TranscoderOutput(output));
            byte[] pdf = output.toByteArray();
            if (pdf.length < 5 || pdf[0] != '%' || pdf[1] != 'P' || pdf[2] != 'D' || pdf[3] != 'F' || pdf[4] != '-')
                throw new IllegalStateException("PDF renderer returned an invalid document.");
            return pdf;
        } catch (TranscoderException ex) {
            throw new IllegalStateException("Unable to render A3 PDF.", ex);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Unable to close PDF output.", ex);
        }
    }

    public String fileName(DrawingSpec spec) {
        String revision = spec.revision() == null || spec.revision().isBlank() ? "P0" : spec.revision().trim();
        return safe(spec.drawingNumber()) + "-" + safe(revision) + ".pdf";
    }

    private String safe(String value) {
        String text = value == null || value.isBlank() ? "drawing" : value.trim();
        return text.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}