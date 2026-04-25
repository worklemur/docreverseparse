package ru.docflow.service;

public class OcrResult {

    private final String text;
    private final boolean ocrApplied;

    public OcrResult(String text, boolean ocrApplied) {
        this.text = text;
        this.ocrApplied = ocrApplied;
    }

    public String getText() {
        return text;
    }

    public boolean isOcrApplied() {
        return ocrApplied;
    }
}
