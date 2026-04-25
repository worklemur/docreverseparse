package ru.docflow.service;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.Test;
import ru.docflow.entity.DocumentFormat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ConversionServiceTest {

    private final ConversionService conversionService = new ConversionService();

    @Test
    void docxToHtmlKeepsParagraphText() throws Exception {
        byte[] docx = createDocx("DocFlow paragraph");

        String html = conversionService.toHtml(DocumentFormat.DOCX, docx, null);

        assertThat(html).contains("DocFlow paragraph");
        assertThat(html).contains("<p>");
    }

    @Test
    void xlsxToHtmlRendersTable() throws Exception {
        byte[] xlsx = createXlsx("Invoice", "1000");

        String html = conversionService.toHtml(DocumentFormat.XLSX, xlsx, null);

        assertThat(html).contains("<table");
        assertThat(html).contains("Invoice");
        assertThat(html).contains("1000");
    }

    @Test
    void htmlToDocxCreatesReadableDocument() throws Exception {
        byte[] docx = conversionService.htmlToDocx("<h1>Title</h1><p>Hello</p>");

        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(docx))) {
            String text = document.getParagraphs()
                    .stream()
                    .map(XWPFParagraph::getText)
                    .reduce("", (left, right) -> left + " " + right);
            assertThat(text).contains("Title").contains("Hello");
        }
    }

    @Test
    void htmlToPdfCreatesPdfBytes() {
        byte[] pdf = conversionService.htmlToPdf("<html><body><p>Hello PDF</p></body></html>");

        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
    }

    private byte[] createDocx(String text) throws Exception {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            XWPFParagraph paragraph = document.createParagraph();
            XWPFRun run = paragraph.createRun();
            run.setBold(true);
            run.setText(text);
            document.write(output);
            return output.toByteArray();
        }
    }

    private byte[] createXlsx(String first, String second) throws Exception {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sheet1");
            Row row = sheet.createRow(0);
            row.createCell(0).setCellValue(first);
            row.createCell(1).setCellValue(second);
            workbook.write(output);
            return output.toByteArray();
        }
    }
}
