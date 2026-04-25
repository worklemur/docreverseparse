package ru.docflow.dto;

import ru.docflow.entity.Document;

import java.time.Instant;
import java.util.UUID;

public class DocumentResponse {

    private UUID id;
    private String fileName;
    private String originalFormat;
    private String status;
    private boolean ocrProcessed;
    private Instant createdAt;
    private Instant updatedAt;

    public DocumentResponse() {
    }

    public static DocumentResponse from(Document document) {
        DocumentResponse response = new DocumentResponse();
        response.setId(document.getId());
        response.setFileName(document.getFileName());
        response.setOriginalFormat(document.getOriginalFormat().name());
        response.setStatus(document.getStatus().name());
        response.setOcrProcessed(document.getOcrText() != null && !document.getOcrText().isBlank());
        response.setCreatedAt(document.getCreatedAt());
        response.setUpdatedAt(document.getUpdatedAt());
        return response;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getOriginalFormat() {
        return originalFormat;
    }

    public void setOriginalFormat(String originalFormat) {
        this.originalFormat = originalFormat;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isOcrProcessed() {
        return ocrProcessed;
    }

    public void setOcrProcessed(boolean ocrProcessed) {
        this.ocrProcessed = ocrProcessed;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
