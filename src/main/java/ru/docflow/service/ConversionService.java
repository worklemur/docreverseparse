package ru.docflow.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.BodyElementType;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.xhtmlrenderer.pdf.ITextRenderer;
import ru.docflow.entity.DocumentFormat;
import ru.docflow.exception.BadRequestException;
import ru.docflow.exception.ProcessingException;
import ru.docflow.service.pdf.PdfRoundTripService;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class ConversionService {

    private final PdfRoundTripService pdfRoundTripService;

    // Конструктор без аргументов оставлен для простых unit-тестов без Spring-контекста.
    public ConversionService() {
        this(new PdfRoundTripService());
    }

    @Autowired
    public ConversionService(PdfRoundTripService pdfRoundTripService) {
        this.pdfRoundTripService = pdfRoundTripService;
    }

    /**
     * Единая точка входа для построения HTML-представления.
     * PDF специально уводим в hybrid round-trip режим, потому что обычный HTML layout
     * не умеет без потерь сохранять координаты, графику и размеры страниц.
     */
    public String toHtml(DocumentFormat format, byte[] content, String ocrText) {
        return switch (format) {
            case DOCX -> docxToHtml(content);
            case XLSX -> xlsxToHtml(content);
            case PDF -> pdfToHtml(content, ocrText);
            case HTML -> normalizeHtml(new String(content, StandardCharsets.UTF_8));
        };
    }

    public byte[] htmlToFormat(String htmlContent, String targetFormat) {
        String normalizedFormat = targetFormat == null ? "" : targetFormat.trim().toUpperCase(Locale.ROOT);
        return switch (normalizedFormat) {
            case "PDF" -> htmlToPdf(htmlContent);
            case "DOCX" -> htmlToDocx(htmlContent);
            case "XLSX" -> htmlToXlsx(htmlContent);
            default -> throw new BadRequestException("targetFormat должен быть PDF, DOCX или XLSX");
        };
    }

    public String docxToHtml(byte[] bytes) {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"UTF-8\"></head><body>");

            // Для DOCX берем только понятную структуру: абзацы, таблицы и встроенные картинки.
            // Этого достаточно для демо-ЭДО и не превращает код в полноценный офисный рендерер.
            for (IBodyElement element : document.getBodyElements()) {
                if (element.getElementType() == BodyElementType.PARAGRAPH) {
                    html.append(renderParagraph((XWPFParagraph) element));
                } else if (element.getElementType() == BodyElementType.TABLE) {
                    html.append(renderTable((XWPFTable) element));
                }
            }

            html.append("</body></html>");
            return normalizeHtml(html.toString());
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось конвертировать DOCX в HTML", exception);
        }
    }

    public String xlsxToHtml(byte[] bytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            DataFormatter formatter = new DataFormatter(Locale.forLanguageTag("ru"));
            StringBuilder html = new StringBuilder("<!doctype html><html><head><meta charset=\"UTF-8\"></head><body>");

            for (int sheetIndex = 0; sheetIndex < workbook.getNumberOfSheets(); sheetIndex++) {
                Sheet sheet = workbook.getSheetAt(sheetIndex);
                html.append("<h2>").append(escape(sheet.getSheetName())).append("</h2>");
                html.append("<table style=\"border-collapse:collapse;width:100%;\">");
                for (Row row : sheet) {
                    html.append("<tr>");
                    short lastCellNum = row.getLastCellNum();
                    for (int cellIndex = 0; cellIndex < Math.max(lastCellNum, 0); cellIndex++) {
                        Cell cell = row.getCell(cellIndex);
                        String value = cell == null ? "" : formatter.formatCellValue(cell);
                        html.append("<td style=\"border:1px solid #999;padding:4px;vertical-align:top;\">")
                                .append(escape(value))
                                .append("</td>");
                    }
                    html.append("</tr>");
                }
                html.append("</table>");
            }

            html.append("</body></html>");
            return html.toString();
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось конвертировать XLSX в HTML", exception);
        }
    }

    public String pdfToHtml(byte[] bytes, String ocrText) {
        return pdfRoundTripService.pdfToHybridHtml(bytes, ocrText);
    }

    public byte[] htmlToPdf(String htmlContent) {
        if (pdfRoundTripService.isRoundTripHtml(htmlContent)) {
            return pdfRoundTripService.hybridHtmlToPdf(htmlContent);
        }

        // Обычный HTML оставляем на Flying Saucer: он хорошо подходит для flow-документов,
        // но не используется для PDF round-trip, где важна геометрия исходной страницы.
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            String xhtml = toXhtml(htmlContent);
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(xhtml);
            renderer.layout();
            renderer.createPDF(output);
            return output.toByteArray();
        } catch (Exception exception) {
            throw new ProcessingException("Не удалось конвертировать HTML в PDF", exception);
        }
    }

    public byte[] htmlToDocx(String htmlContent) {
        org.jsoup.nodes.Document html = Jsoup.parse(htmlContent);
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            for (Element element : html.body().children()) {
                if ("table".equalsIgnoreCase(element.tagName())) {
                    appendTableToDocx(document, element);
                } else {
                    appendParagraphToDocx(document, element.text());
                }
            }

            if (html.body().children().isEmpty()) {
                appendParagraphToDocx(document, html.body().text());
            }

            document.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось конвертировать HTML в DOCX", exception);
        }
    }

    public byte[] htmlToXlsx(String htmlContent) {
        org.jsoup.nodes.Document html = Jsoup.parse(htmlContent);
        Element table = html.selectFirst("table");
        if (table == null) {
            throw new BadRequestException("Для конвертации HTML в XLSX нужен хотя бы один table");
        }

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Document");
            int rowIndex = 0;
            for (Element rowElement : table.select("tr")) {
                Row row = sheet.createRow(rowIndex++);
                int cellIndex = 0;
                for (Element cellElement : rowElement.select("th,td")) {
                    row.createCell(cellIndex++).setCellValue(cellElement.text());
                }
            }
            for (int i = 0; i < 20; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ProcessingException("Не удалось конвертировать HTML в XLSX", exception);
        }
    }

    public String normalizeHtml(String html) {
        // Jsoup выступает простым предохранителем: убирает опасную разметку,
        // но оставляет стили и data:image, необходимые для preview.
        Safelist safelist = Safelist.relaxed()
                .addTags("html", "head", "body", "meta", "style")
                .addAttributes(":all", "style", "class")
                .addAttributes("img", "src", "alt")
                .addProtocols("img", "src", "data", "http", "https");
        return Jsoup.clean(html, "", safelist, new org.jsoup.nodes.Document.OutputSettings().prettyPrint(false));
    }

    private String renderParagraph(XWPFParagraph paragraph) {
        StringBuilder html = new StringBuilder("<p>");
        for (XWPFRun run : paragraph.getRuns()) {
            String text = escape(run.text());
            if (!text.isBlank()) {
                if (run.isBold()) {
                    text = "<strong>" + text + "</strong>";
                }
                if (run.isItalic()) {
                    text = "<em>" + text + "</em>";
                }
                html.append(text);
            }
            run.getEmbeddedPictures().forEach(picture -> {
                byte[] data = picture.getPictureData().getData();
                String extension = picture.getPictureData().suggestFileExtension();
                String base64 = Base64.getEncoder().encodeToString(data);
                html.append("<img src=\"data:image/")
                        .append(extension)
                        .append(";base64,")
                        .append(base64)
                        .append("\" alt=\"image\"/>");
            });
        }
        html.append("</p>");
        return html.toString();
    }

    private String renderTable(XWPFTable table) {
        StringBuilder html = new StringBuilder("<table style=\"border-collapse:collapse;width:100%;\">");
        for (XWPFTableRow row : table.getRows()) {
            html.append("<tr>");
            for (XWPFTableCell cell : row.getTableCells()) {
                html.append("<td style=\"border:1px solid #999;padding:4px;\">");
                for (XWPFParagraph paragraph : cell.getParagraphs()) {
                    html.append(renderParagraph(paragraph));
                }
                html.append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</table>");
        return html.toString();
    }

    private String toXhtml(String htmlContent) {
        org.jsoup.nodes.Document document = Jsoup.parse(htmlContent);
        document.outputSettings()
                .syntax(org.jsoup.nodes.Document.OutputSettings.Syntax.xml)
                .escapeMode(org.jsoup.nodes.Entities.EscapeMode.xhtml)
                .charset(StandardCharsets.UTF_8)
                .prettyPrint(false);
        if (document.selectFirst("meta[charset]") == null) {
            document.head().prepend("<meta charset=\"UTF-8\"/>");
        }
        return document.html();
    }

    private void appendParagraphToDocx(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        XWPFRun run = paragraph.createRun();
        run.setText(text == null ? "" : text);
    }

    private void appendTableToDocx(XWPFDocument document, Element tableElement) {
        List<Element> rows = tableElement.select("tr");
        if (rows.isEmpty()) {
            return;
        }

        int columnCount = Math.max(1, rows.get(0).select("th,td").size());
        XWPFTable table = document.createTable(rows.size(), columnCount);
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            XWPFTableRow row = table.getRow(rowIndex);
            List<Element> cells = rows.get(rowIndex).select("th,td");
            for (int cellIndex = 0; cellIndex < cells.size(); cellIndex++) {
                XWPFTableCell cell = cellIndex < row.getTableCells().size()
                        ? row.getCell(cellIndex)
                        : row.addNewTableCell();
                cell.removeParagraph(0);
                XWPFParagraph paragraph = cell.addParagraph();
                paragraph.createRun().setText(cells.get(cellIndex).text());
            }
        }
    }

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? "" : text, StandardCharsets.UTF_8.name());
    }
}
