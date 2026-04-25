package ru.docflow.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class OcrServiceTest {

    @Test
    void extractTextOrOcrReturnsTextLayerWhenPdfContainsText() throws Exception {
        AtomicBoolean ocrCalled = new AtomicBoolean(false);
        OcrService service = new OcrService(image -> {
            ocrCalled.set(true);
            return "ocr text";
        });

        OcrResult result = service.extractTextOrOcr(createTextPdf("Hello DocFlow"));

        assertThat(result.isOcrApplied()).isFalse();
        assertThat(result.getText()).contains("Hello DocFlow");
        assertThat(ocrCalled).isFalse();
    }

    @Test
    void extractTextOrOcrUsesTesseractClientWhenTextLayerIsMissing() throws Exception {
        OcrService service = new OcrService(image -> "recognized text");

        OcrResult result = service.extractTextOrOcr(createBlankPdf());

        assertThat(result.isOcrApplied()).isTrue();
        assertThat(result.getText()).contains("recognized text");
        assertThat(result.getText()).contains("Страница 1");
    }

    private byte[] createTextPdf(String text) throws Exception {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.beginText();
                contentStream.setFont(PDType1Font.HELVETICA, 14);
                contentStream.newLineAtOffset(72, 720);
                contentStream.showText(text);
                contentStream.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    private byte[] createBlankPdf() throws Exception {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.save(output);
            return output.toByteArray();
        }
    }
}
