package ru.docflow.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import ru.docflow.exception.BadRequestException;
import ru.docflow.exception.ProcessingException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class PdfRoundTripService {

    public static final String ROUNDTRIP_MARKER = "data-docflow-kind=\"pdf-roundtrip\"";
    private static final int PAGE_RENDER_DPI = 144;

    private final PdfPageRenderer pageRenderer;
    private final PdfTextLayerExtractor textLayerExtractor;

    // Нужен для unit-тестов: сервис можно поднять без Spring и без моков.
    public PdfRoundTripService() {
        this(new PdfPageRenderer(), new PdfTextLayerExtractor());
    }

    @Autowired
    public PdfRoundTripService(PdfPageRenderer pageRenderer, PdfTextLayerExtractor textLayerExtractor) {
        this.pageRenderer = pageRenderer;
        this.textLayerExtractor = textLayerExtractor;
    }

    public boolean isRoundTripHtml(String htmlContent) {
        return htmlContent != null && htmlContent.contains(ROUNDTRIP_MARKER);
    }

    public String pdfToHybridHtml(byte[] pdfBytes, String ocrText) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes))) {
            // Главная идея fidelity: не пытаемся "переверстать" PDF,
            // а сохраняем каждую страницу как точный визуальный слой.
            List<PdfPageImage> pages = pageRenderer.renderPages(document, PAGE_RENDER_DPI);
            List<PdfTextBlock> textBlocks = textLayerExtractor.extract(document);
            return buildHtml(pages, textBlocks, ocrText);
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось построить точный HTML preview для PDF", exception);
        }
    }

    public byte[] hybridHtmlToPdf(String htmlContent) {
        org.jsoup.nodes.Document html = Jsoup.parse(htmlContent);
        List<Element> pages = html.select("[data-docflow-kind=pdf-roundtrip]");
        if (pages.isEmpty()) {
            throw new BadRequestException("HTML не содержит DocFlow PDF round-trip metadata");
        }

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (Element pageElement : pages) {
                appendPage(document, pageElement);
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось восстановить PDF из hybrid HTML", exception);
        }
    }

    private String buildHtml(List<PdfPageImage> pages, List<PdfTextBlock> textBlocks, String ocrText) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html><head><meta charset=\"UTF-8\">");
        html.append("<style>");
        html.append("body{margin:0;background:#eef2f7;font-family:Arial,sans-serif;}");
        html.append(".docflow-pdf-document{padding:24px;display:grid;gap:24px;justify-content:center;}");
        html.append(".docflow-pdf-page{position:relative;background:#fff;box-shadow:0 16px 50px rgba(15,23,42,.18);overflow:hidden;}");
        html.append(".docflow-page-image{position:absolute;inset:0;width:100%;height:100%;object-fit:fill;z-index:1;}");
        html.append(".docflow-text-layer{position:absolute;inset:0;z-index:2;}");
        html.append(".docflow-text-block{position:absolute;white-space:pre;color:transparent;user-select:text;}");
        html.append(".docflow-ocr-text{display:none;}");
        html.append("</style></head><body><main class=\"docflow-pdf-document\" data-docflow-version=\"1\">");

        for (PdfPageImage page : pages) {
            // Размеры пишем в PDF points: так обратная сборка не зависит от CSS px и DPI браузера.
            html.append("<section class=\"docflow-pdf-page\" data-docflow-kind=\"pdf-roundtrip\"")
                    .append(" data-page-index=\"").append(page.getPageIndex()).append("\"")
                    .append(" data-width-pt=\"").append(format(page.getWidthPt())).append("\"")
                    .append(" data-height-pt=\"").append(format(page.getHeightPt())).append("\"")
                    .append(" data-dpi=\"").append(page.getDpi()).append("\"")
                    .append(" style=\"width:").append(format(page.getWidthPt())).append("pt;height:")
                    .append(format(page.getHeightPt())).append("pt;\">");
            html.append("<img class=\"docflow-page-image\" data-page-image=\"true\" alt=\"PDF page ")
                    .append(page.getPageIndex() + 1)
                    .append("\" src=\"data:image/png;base64,")
                    .append(page.getPngBase64())
                    .append("\"/>");
            html.append("<div class=\"docflow-text-layer\" aria-label=\"Текстовый слой PDF\">");
            textBlocks.stream()
                    .filter(block -> block.getPageIndex() == page.getPageIndex())
                    .forEach(block -> appendTextBlock(html, block));
            html.append("</div></section>");
        }

        if (ocrText != null && !ocrText.isBlank()) {
            html.append("<pre class=\"docflow-ocr-text\" data-ocr-text=\"true\">")
                    .append(escape(ocrText))
                    .append("</pre>");
        }

        html.append("</main></body></html>");
        return html.toString();
    }

    private void appendTextBlock(StringBuilder html, PdfTextBlock block) {
        html.append("<span class=\"docflow-text-block\" data-text-block=\"true\"")
                .append(" data-page-index=\"").append(block.getPageIndex()).append("\"")
                .append(" data-x=\"").append(format(block.getX())).append("\"")
                .append(" data-y=\"").append(format(block.getY())).append("\"")
                .append(" data-width=\"").append(format(block.getWidth())).append("\"")
                .append(" data-height=\"").append(format(block.getHeight())).append("\"")
                .append(" data-font-size=\"").append(format(block.getFontSize())).append("\"")
                .append(" style=\"left:").append(format(block.getX())).append("pt;top:")
                .append(format(block.getY())).append("pt;font-size:")
                .append(format(block.getFontSize())).append("pt;\">")
                .append(escape(block.getText()))
                .append("</span>");
    }

    private void appendPage(PDDocument document, Element pageElement) throws IOException {
        float widthPt = parseFloat(pageElement.attr("data-width-pt"), "data-width-pt");
        float heightPt = parseFloat(pageElement.attr("data-height-pt"), "data-height-pt");
        PDPage page = new PDPage(new PDRectangle(widthPt, heightPt));
        document.addPage(page);

        String imageDataUri = imageDataUri(pageElement);
        byte[] imageBytes = decodeDataUri(imageDataUri);
        PDImageXObject image = PDImageXObject.createFromByteArray(document, imageBytes, "page-background");

        try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
            // Фон кладется ровно в границы страницы, поэтому визуальная часть совпадает с исходным PDF.
            contentStream.drawImage(image, 0, 0, widthPt, heightPt);
            addHiddenTextLayer(contentStream, pageElement, heightPt);
        }
    }

    private void addHiddenTextLayer(PDPageContentStream contentStream, Element pageElement, float pageHeightPt) throws IOException {
        for (Element textBlock : pageElement.select("[data-text-block=true]")) {
            String text = textBlock.text();
            if (text.isBlank() || !isWinAnsiCompatible(text)) {
                continue;
            }

            float x = parseFloat(textBlock.attr("data-x"), "data-x");
            float y = parseFloat(textBlock.attr("data-y"), "data-y");
            float fontSize = Math.max(1f, parseFloat(textBlock.attr("data-font-size"), "data-font-size"));

            contentStream.beginText();
            // Текст добавляем невидимым: PDF остается визуально равен background-слою,
            // но в просмотрщиках сохраняется возможность поиска и выделения латиницы/цифр.
            contentStream.setRenderingMode(RenderingMode.NEITHER);
            contentStream.setFont(PDType1Font.HELVETICA, fontSize);
            contentStream.newLineAtOffset(x, pageHeightPt - y);
            contentStream.showText(text);
            contentStream.endText();
        }
    }

    private String imageDataUri(Element pageElement) {
        Element image = pageElement.selectFirst("[data-page-image=true]");
        if (image == null || image.attr("src").isBlank()) {
            throw new BadRequestException("В round-trip HTML не найдено изображение страницы");
        }
        return image.attr("src");
    }

    private byte[] decodeDataUri(String dataUri) {
        int commaIndex = dataUri.indexOf(',');
        if (commaIndex < 0) {
            throw new BadRequestException("Некорректный data URI изображения страницы");
        }
        return Base64.getDecoder().decode(dataUri.substring(commaIndex + 1));
    }

    private float parseFloat(String value, String fieldName) {
        try {
            return Float.parseFloat(value);
        } catch (NumberFormatException exception) {
            throw new BadRequestException("Некорректное значение " + fieldName + " в round-trip HTML", exception);
        }
    }

    private boolean isWinAnsiCompatible(String text) {
        try {
            PDType1Font.HELVETICA.encode(text);
            return true;
        } catch (IOException | IllegalArgumentException exception) {
            return false;
        }
    }

    private String format(float value) {
        return String.format(Locale.US, "%.3f", value);
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? "" : text, StandardCharsets.UTF_8.name());
    }
}
