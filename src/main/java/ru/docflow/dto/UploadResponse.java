package ru.docflow.dto;

import java.util.UUID;

public class UploadResponse {

    private UUID id;
    private String fileName;
    private String format;
    private String status;
    private String message;

    public UploadResponse() {
    }

    public UploadResponse(UUID id, String fileName, String format, String status, String message) {
        this.id = id;
        this.fileName = fileName;
        this.format = format;
        this.status = status;
        this.message = message;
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

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
