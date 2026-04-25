package ru.docflow.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import ru.docflow.exception.ProcessingException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@Service
public class VisualDiffService {

    public double calculateMismatchRatio(byte[] expectedPdf, byte[] actualPdf, int dpi) {
        try (PDDocument expectedDocument = PDDocument.load(new ByteArrayInputStream(expectedPdf));
             PDDocument actualDocument = PDDocument.load(new ByteArrayInputStream(actualPdf))) {
            if (expectedDocument.getNumberOfPages() != actualDocument.getNumberOfPages()) {
                return 1.0d;
            }

            PDFRenderer expectedRenderer = new PDFRenderer(expectedDocument);
            PDFRenderer actualRenderer = new PDFRenderer(actualDocument);
            long mismatchPixels = 0;
            long totalPixels = 0;

            for (int pageIndex = 0; pageIndex < expectedDocument.getNumberOfPages(); pageIndex++) {
                BufferedImage expected = expectedRenderer.renderImageWithDPI(pageIndex, dpi, ImageType.RGB);
                BufferedImage actual = actualRenderer.renderImageWithDPI(pageIndex, dpi, ImageType.RGB);
                if (expected.getWidth() != actual.getWidth() || expected.getHeight() != actual.getHeight()) {
                    return 1.0d;
                }

                for (int y = 0; y < expected.getHeight(); y++) {
                    for (int x = 0; x < expected.getWidth(); x++) {
                        totalPixels++;
                        // Небольшой порог нужен из-за антиалиасинга PDFBox при повторном рендере.
                        if (pixelDistance(expected.getRGB(x, y), actual.getRGB(x, y)) > 12) {
                            mismatchPixels++;
                        }
                    }
                }
            }

            return totalPixels == 0 ? 0.0d : (double) mismatchPixels / totalPixels;
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось выполнить visual diff PDF", exception);
        }
    }

    private int pixelDistance(int firstRgb, int secondRgb) {
        int red = Math.abs(((firstRgb >> 16) & 0xff) - ((secondRgb >> 16) & 0xff));
        int green = Math.abs(((firstRgb >> 8) & 0xff) - ((secondRgb >> 8) & 0xff));
        int blue = Math.abs((firstRgb & 0xff) - (secondRgb & 0xff));
        return Math.max(red, Math.max(green, blue));
    }
}
