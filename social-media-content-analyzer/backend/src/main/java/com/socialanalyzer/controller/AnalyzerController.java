package com.socialanalyzer.controller;

import com.socialanalyzer.service.ContentAnalyzerService;
import com.socialanalyzer.service.DocumentExtractionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AnalyzerController {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final DocumentExtractionService extractionService;
    private final ContentAnalyzerService analyzerService;

    public AnalyzerController(DocumentExtractionService extractionService,
                              ContentAnalyzerService analyzerService) {
        this.extractionService = extractionService;
        this.analyzerService = analyzerService;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> analyze(@RequestParam("file") MultipartFile file) {
        try {
            validate(file);
            String text = extractionService.extract(file);
            Map<String, Object> analysis = analyzerService.analyze(text);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("fileName", safeFilename(file.getOriginalFilename()));
            response.put("fileType", file.getContentType());
            response.put("text", text);
            response.putAll(analysis);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(error(ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("The content could not be analyzed. Please try another file."));
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file before analyzing.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileTooLargeException("File size must be 10 MB or less.");
        }

        String name = safeFilename(file.getOriginalFilename()).toLowerCase();
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase();

        boolean allowed = name.endsWith(".pdf") || name.endsWith(".png")
                || name.endsWith(".jpg") || name.endsWith(".jpeg");

        if (!allowed) {
            throw new IllegalArgumentException("Unsupported file type. Please upload PDF, PNG, JPG or JPEG.");
        }

        boolean typeAllowed = type.equals("application/pdf")
                || type.equals("image/png")
                || type.equals("image/jpeg")
                || type.equals("image/jpg")
                || type.isBlank();

        if (!typeAllowed) {
            throw new IllegalArgumentException("The selected file type is not supported.");
        }
    }

    private String safeFilename(String filename) {
        if (filename == null || filename.isBlank()) return "unknown-file";
        return filename.replace("\\", "/").substring(filename.replace("\\", "/").lastIndexOf('/') + 1);
    }

    private Map<String, String> error(String message) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("message", message == null || message.isBlank()
                ? "The request could not be processed." : message);
        return body;
    }

    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    private static class FileTooLargeException extends RuntimeException {
        FileTooLargeException(String message) {
            super(message);
        }
    }
}
