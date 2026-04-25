package ru.docflow.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import ru.docflow.service.ConversionService;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Offset.offset;

class PdfRoundTripServiceTest {

    private final PdfRoundTripService roundTripService = new PdfRoundTripService();
    private final VisualDiffService visualDiffService = new VisualDiffService();

    @Test
    void pdfToHybridHtmlContainsPageMetadataBackgroundAndTextLayer() throws Exception {
        byte[] pdf = createFixturePdf();

        String html = roundTripService.pdfToHybridHtml(pdf, null);

        assertThat(html)
                .contains("data-docflow-kind=\"pdf-roundtrip\"")
                .contains("data-width-pt=\"")
                .contains("data-height-pt=\"")
                .contains("data-page-image=\"true\"")
                .contains("data-text-block=\"true\"")
                .contains("DocFlow Visual Roundtrip");
    }

    @Test
    void hybridHtmlToPdfPreservesPagesSizesAndVisualRendering() throws Exception {
        byte[] sourcePdf = createFixturePdf();

        String html = roundTripService.pdfToHybridHtml(sourcePdf, null);
        byte[] resultPdf = roundTripService.hybridHtmlToPdf(html);

        try (PDDocument source = PDDocument.load(new ByteArrayInputStream(sourcePdf));
             PDDocument result = PDDocument.load(new ByteArrayInputStream(resultPdf))) {
            assertThat(result.getNumberOfPages()).isEqualTo(source.getNumberOfPages());
            assertThat(result.getPage(0).getMediaBox().getWidth()).isCloseTo(source.getPage(0).getMediaBox().getWidth(), offset(0.01f));
            assertThat(result.getPage(0).getMediaBox().getHeight()).isCloseTo(source.getPage(0).getMediaBox().getHeight(), offset(0.01f));
            assertThat(result.getPage(1).getMediaBox().getWidth()).isCloseTo(source.getPage(1).getMediaBox().getWidth(), offset(0.01f));
            assertThat(result.getPage(1).getMediaBox().getHeight()).isCloseTo(source.getPage(1).getMediaBox().getHeight(), offset(0.01f));
        }

        double mismatchRatio = visualDiffService.calculateMismatchRatio(sourcePdf, resultPdf, 144);
        assertThat(mismatchRatio).isLessThanOrEqualTo(0.005d);
    }

    @Test
    void conversionServiceRoutesRoundTripHtmlThroughPdfBox() throws Exception {
        ConversionService conversionService = new ConversionService(roundTripService);
        byte[] sourcePdf = createFixturePdf();
        String html = conversionService.toHtml(ru.docflow.entity.DocumentFormat.PDF, sourcePdf, null);

        byte[] resultPdf = conversionService.htmlToPdf(html);

        assertThat(new String(resultPdf, 0, 4)).isEqualTo("%PDF");
        assertThat(visualDiffService.calculateMismatchRatio(sourcePdf, resultPdf, 144)).isLessThanOrEqualTo(0.005d);
    }

    private byte[] createFixturePdf() throws Exception {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage firstPage = new PDPage(PDRectangle.A4);
            document.addPage(firstPage);
            try (PDPageContentStream content = new PDPageContentStream(document, firstPage)) {
                content.setNonStrokingColor(248, 250, 252);
                content.addRect(0, 0, PDRectangle.A4.getWidth(), PDRectangle.A4.getHeight());
                content.fill();
                content.setStrokingColor(37, 99, 235);
                content.setLineWidth(2);
                content.addRect(72, 600, 450, 120);
                content.stroke();
                content.beginText();
                content.setNonStrokingColor(15, 23, 42);
                content.setFont(PDType1Font.HELVETICA_BOLD, 22);
                content.newLineAtOffset(92, 685);
                content.showText("DocFlow Visual Roundtrip");
                content.endText();
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(92, 650);
                content.showText("PDF -> HTML -> PDF visual fidelity fixture");
                content.endText();
            }

            PDPage secondPage = new PDPage(new PDRectangle(420, 320));
            document.addPage(secondPage);
            try (PDPageContentStream content = new PDPageContentStream(document, secondPage)) {
                content.setNonStrokingColor(255, 255, 255);
                content.addRect(0, 0, 420, 320);
                content.fill();
                content.setStrokingColor(100, 116, 139);
                for (int i = 0; i <= 3; i++) {
                    content.moveTo(40, 240 - i * 40);
                    content.lineTo(380, 240 - i * 40);
                }
                for (int i = 0; i <= 2; i++) {
                    content.moveTo(40 + i * 170, 120);
                    content.lineTo(40 + i * 170, 240);
                }
                content.stroke();
                content.beginText();
                content.setNonStrokingColor(15, 23, 42);
                content.setFont(PDType1Font.HELVETICA, 14);
                content.newLineAtOffset(56, 214);
                content.showText("Invoice");
                content.newLineAtOffset(170, 0);
                content.showText("1000");
                content.endText();
            }

            document.save(output);
            return output.toByteArray();
        }
    }
}
