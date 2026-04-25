package ru.docflow.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.docflow.exception.ProcessingException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@Service
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);
    private static final int OCR_DPI = 300;

    private final TesseractClient tesseractClient;

    public OcrService(TesseractClient tesseractClient) {
        this.tesseractClient = tesseractClient;
    }

    public OcrResult extractTextOrOcr(byte[] pdfBytes) {
        String textLayer = extractTextLayer(pdfBytes);
        if (!textLayer.isBlank()) {
            // Если PDF уже содержит нормальный текстовый слой, OCR только ухудшит качество:
            // появятся ошибки распознавания и лишнее время обработки.
            log.info("PDF содержит текстовый слой, OCR не требуется");
            return new OcrResult(textLayer, false);
        }

        log.info("Текстовый слой PDF не найден, запускается OCR");
        return new OcrResult(performOcr(pdfBytes), true);
    }

    public String performOcr(byte[] pdfBytes) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            PDFRenderer renderer = new PDFRenderer(document);
            StringBuilder result = new StringBuilder();

            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                // 300 DPI - практичный компромисс для Tesseract: текст читается лучше,
                // но память не растет так резко, как при 400-600 DPI.
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, OCR_DPI, ImageType.RGB);
                String pageText = tesseractClient.doOcr(image);
                result.append("=== Страница ").append(pageIndex + 1).append(" ===\n");
                result.append(pageText == null ? "" : pageText.trim()).append("\n\n");
            }

            return result.toString().trim();
        } catch (Exception exception) {
            throw new ProcessingException("Не удалось выполнить OCR PDF. Проверьте TESSDATA_PREFIX и наличие rus.traineddata", exception);
        }
    }

    public String extractTextLayer(byte[] pdfBytes) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document).trim();
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось прочитать PDF для извлечения текста", exception);
        }
    }
}
