package ru.docflow.controller;

import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import ru.docflow.dto.ConvertRequest;
import ru.docflow.dto.DocumentResponse;
import ru.docflow.dto.FilePayload;
import ru.docflow.dto.UploadResponse;
import ru.docflow.service.DocumentService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<DocumentResponse> findAll() {
        return documentService.findAll();
    }

    @GetMapping("/{id}")
    public DocumentResponse findById(@PathVariable UUID id) {
        return documentService.findResponseById(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadOriginal(@PathVariable UUID id) {
        return fileResponse(documentService.downloadOriginal(id));
    }

    @GetMapping(value = "/{id}/html", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> html(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(documentService.getHtml(id));
    }

    @GetMapping(value = "/{id}/ocr-text", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> ocrText(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(documentService.getOcrText(id));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(@RequestParam("file") MultipartFile file) {
        return documentService.upload(file);
    }

    @PostMapping("/convert")
    public ResponseEntity<byte[]> convert(@Valid @RequestBody ConvertRequest request) {
        // Этот endpoint сознательно оставлен универсальным: обычный HTML и hybrid PDF HTML
        // различаются внутри сервиса по metadata, а внешний контракт остается простым.
        return fileResponse(documentService.convert(request));
    }

    @PostMapping(value = "/{id}/sign", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> sign(
            @PathVariable UUID id,
            @RequestParam("signatureImage") MultipartFile signatureImage,
            @RequestParam(value = "password", required = false) String password
    ) {
        return fileResponse(documentService.sign(id, signatureImage, password));
    }

    private ResponseEntity<byte[]> fileResponse(FilePayload payload) {
        // UTF-8 filename важен для русских имен файлов в браузере и curl.
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(payload.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(payload.getContentType()))
                .body(payload.getBytes());
    }
}
