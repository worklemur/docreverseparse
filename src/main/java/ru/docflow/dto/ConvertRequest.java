package ru.docflow.dto;

import jakarta.validation.constraints.NotBlank;

public class ConvertRequest {

    @NotBlank(message = "htmlContent не должен быть пустым")
    private String htmlContent;

    @NotBlank(message = "targetFormat должен быть PDF, DOCX или XLSX")
    private String targetFormat;

    public ConvertRequest() {
    }

    public String getHtmlContent() {
        return htmlContent;
    }

    public void setHtmlContent(String htmlContent) {
        this.htmlContent = htmlContent;
    }

    public String getTargetFormat() {
        return targetFormat;
    }

    public void setTargetFormat(String targetFormat) {
        this.targetFormat = targetFormat;
    }
}
