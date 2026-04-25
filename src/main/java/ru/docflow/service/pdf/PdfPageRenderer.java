package ru.docflow.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Component
public class PdfPageRenderer {

    public List<PdfPageImage> renderPages(PDDocument document, int dpi) throws IOException {
        PDFRenderer renderer = new PDFRenderer(document);
        List<PdfPageImage> pages = new ArrayList<>();

        for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
            // Рендерим в RGB без альфы: так PNG стабильнее сравнивать в visual diff тестах.
            BufferedImage image = renderer.renderImageWithDPI(pageIndex, dpi, ImageType.RGB);
            PDRectangle mediaBox = document.getPage(pageIndex).getMediaBox();

            PdfPageImage page = new PdfPageImage();
            page.setPageIndex(pageIndex);
            page.setWidthPt(mediaBox.getWidth());
            page.setHeightPt(mediaBox.getHeight());
            page.setDpi(dpi);
            page.setPngBase64(toPngBase64(image));
            pages.add(page);
        }

        return pages;
    }

    private String toPngBase64(BufferedImage image) throws IOException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        }
    }
}
