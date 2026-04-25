package ru.docflow.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.docflow.dto.ConvertRequest;
import ru.docflow.dto.DocumentResponse;
import ru.docflow.dto.FilePayload;
import ru.docflow.dto.UploadResponse;
import ru.docflow.entity.Document;
import ru.docflow.entity.DocumentFormat;
import ru.docflow.entity.DocumentStatus;
import ru.docflow.exception.BadRequestException;
import ru.docflow.exception.NotFoundException;
import ru.docflow.repository.DocumentRepository;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final DocumentRepository documentRepository;
    private final StorageService storageService;
    private final OcrService ocrService;
    private final ConversionService conversionService;
    private final SignService signService;

    public DocumentService(
            DocumentRepository documentRepository,
            StorageService storageService,
            OcrService ocrService,
            ConversionService conversionService,
            SignService signService
    ) {
        this.documentRepository = documentRepository;
        this.storageService = storageService;
        this.ocrService = ocrService;
        this.conversionService = conversionService;
        this.signService = signService;
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> findAll() {
        return documentRepository.findAll()
                .stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse findResponseById(UUID id) {
        return DocumentResponse.from(findById(id));
    }

    @Transactional
    public UploadResponse upload(MultipartFile file) {
        byte[] content = storageService.readFile(file);
        String fileName = storageService.safeFileName(file.getOriginalFilename());
        DocumentFormat format = storageService.detectFormat(fileName, content);

        log.info("Загрузка документа: fileName={}, format={}, size={}", fileName, format, content.length);

        Document document = new Document();
        document.setFileName(fileName);
        document.setOriginalFormat(format);
        document.setContent(content);
        document.setStatus(DocumentStatus.UPLOADED);

        // OCR запускаем только для PDF: DOCX/XLSX/HTML уже имеют текстовую структуру,
        // а у PDF нужно сначала понять, есть ли встроенный текстовый слой.
        String extractedText = null;
        if (format == DocumentFormat.PDF) {
            OcrResult result = ocrService.extractTextOrOcr(content);
            extractedText = result.getText();
            document.setOcrText(extractedText);
            document.setStatus(DocumentStatus.OCR_PROCESSED);
            log.info("PDF обработан: fileName={}, ocrApplied={}", fileName, result.isOcrApplied());
        }

        // HTML сохраняем сразу после загрузки, чтобы фронтенд мог быстро открыть preview
        // без повторной конвертации при каждом запросе.
        String html = conversionService.toHtml(format, content, extractedText);
        document.setHtmlContent(html);
        document.setStatus(DocumentStatus.CONVERTED);

        Document saved = documentRepository.save(document);
        return new UploadResponse(
                saved.getId(),
                saved.getFileName(),
                saved.getOriginalFormat().name(),
                saved.getStatus().name(),
                "Документ загружен и обработан"
        );
    }

    @Transactional(readOnly = true)
    public FilePayload downloadOriginal(UUID id) {
        Document document = findById(id);
        return new FilePayload(
                document.getContent(),
                document.getFileName(),
                document.getOriginalFormat().getContentType()
        );
    }

    @Transactional(readOnly = true)
    public String getHtml(UUID id) {
        Document document = findById(id);
        if (document.getHtmlContent() == null || document.getHtmlContent().isBlank()) {
            throw new NotFoundException("HTML-представление для документа не найдено");
        }
        return document.getHtmlContent();
    }

    @Transactional(readOnly = true)
    public String getOcrText(UUID id) {
        Document document = findById(id);
        if (document.getOcrText() == null || document.getOcrText().isBlank()) {
            return "";
        }
        return document.getOcrText();
    }

    public FilePayload convert(ConvertRequest request) {
        String targetFormat = request.getTargetFormat().trim().toUpperCase(Locale.ROOT);
        // Внутри ConversionService PDF round-trip определяется по data-docflow-kind,
        // поэтому API остается прежним и не ломает Swagger/фронтенд.
        byte[] bytes = conversionService.htmlToFormat(request.getHtmlContent(), targetFormat);
        DocumentFormat format = parseOutputFormat(targetFormat);
        return new FilePayload(bytes, "converted." + format.getExtension(), format.getContentType());
    }

    @Transactional
    public FilePayload sign(UUID id, MultipartFile signatureImage, String password) {
        Document document = findById(id);
        if (document.getOriginalFormat() != DocumentFormat.PDF) {
            throw new BadRequestException("Подписать можно только PDF. Сначала конвертируйте документ в PDF");
        }

        byte[] imageBytes;
        try {
            imageBytes = signatureImage.getBytes();
        } catch (IOException exception) {
            throw new BadRequestException("Не удалось прочитать изображение подписи", exception);
        }

        char[] passwordChars = password == null ? new char[0] : password.toCharArray();
        byte[] signedPdf = signService.signPdf(document.getContent(), imageBytes, passwordChars);
        document.setSignedContent(signedPdf);
        document.setStatus(DocumentStatus.SIGNED);
        documentRepository.save(document);

        String signedName = appendBeforeExtension(document.getFileName(), "-signed", "pdf");
        return new FilePayload(signedPdf, signedName, DocumentFormat.PDF.getContentType());
    }

    private Document findById(UUID id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Документ с id " + id + " не найден"));
    }

    private DocumentFormat parseOutputFormat(String targetFormat) {
        return switch (targetFormat) {
            case "PDF" -> DocumentFormat.PDF;
            case "DOCX" -> DocumentFormat.DOCX;
            case "XLSX" -> DocumentFormat.XLSX;
            default -> throw new BadRequestException("targetFormat должен быть PDF, DOCX или XLSX");
        };
    }

    private String appendBeforeExtension(String fileName, String suffix, String fallbackExtension) {
        int dotIndex = fileName == null ? -1 : fileName.lastIndexOf('.');
        if (dotIndex < 0) {
            return "document" + suffix + "." + fallbackExtension;
        }
        return fileName.substring(0, dotIndex) + suffix + "." + fallbackExtension;
    }
}
