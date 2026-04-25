package ru.docflow.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.docflow.entity.DocumentFormat;
import ru.docflow.exception.BadRequestException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class StorageService {

    public byte[] readFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Файл не передан или пуст");
        }

        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new BadRequestException("Не удалось прочитать загруженный файл", exception);
        }
    }

    public DocumentFormat detectFormat(String fileName, byte[] bytes) {
        // Сначала проверяем сигнатуру файла, потому что расширение легко переименовать вручную.
        DocumentFormat bySignature = detectBySignature(bytes);
        if (bySignature != null) {
            return bySignature;
        }

        String extension = extension(fileName);
        return switch (extension) {
            case "docx" -> DocumentFormat.DOCX;
            case "pdf" -> DocumentFormat.PDF;
            case "xlsx" -> DocumentFormat.XLSX;
            case "html", "htm" -> DocumentFormat.HTML;
            default -> throw new BadRequestException("Поддерживаются только docx, pdf, xlsx и html");
        };
    }

    public String safeFileName(String originalFileName) {
        if (originalFileName == null || originalFileName.isBlank()) {
            return "document";
        }
        return originalFileName.replace("\\", "/").substring(originalFileName.replace("\\", "/").lastIndexOf('/') + 1);
    }

    private DocumentFormat detectBySignature(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }

        if (bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F') {
            return DocumentFormat.PDF;
        }

        if (bytes[0] == 'P' && bytes[1] == 'K') {
            // DOCX и XLSX оба являются ZIP-контейнерами, поэтому смотрим внутренние папки.
            return detectOfficeZip(bytes);
        }

        String prefix = new String(bytes, 0, Math.min(bytes.length, 300), StandardCharsets.UTF_8)
                .toLowerCase(Locale.ROOT)
                .trim();
        if (prefix.startsWith("<!doctype html") || prefix.startsWith("<html") || prefix.contains("<body")) {
            return DocumentFormat.HTML;
        }

        return null;
    }

    private DocumentFormat detectOfficeZip(byte[] bytes) {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.startsWith("word/")) {
                    return DocumentFormat.DOCX;
                }
                if (name.startsWith("xl/")) {
                    return DocumentFormat.XLSX;
                }
            }
        } catch (IOException ignored) {
            return null;
        }
        return null;
    }

    private String extension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
