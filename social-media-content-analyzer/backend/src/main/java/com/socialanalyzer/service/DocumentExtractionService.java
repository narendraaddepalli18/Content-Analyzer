package com.socialanalyzer.service;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class DocumentExtractionService {

    private static final List<String> IMAGE_TYPES = List.of("image/png", "image/jpeg", "image/jpg");

    public String extract(MultipartFile file) throws IOException {
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();

        if ("application/pdf".equalsIgnoreCase(contentType) || filename.endsWith(".pdf")) {
            return extractPdf(file);
        }

        if (IMAGE_TYPES.contains(contentType == null ? "" : contentType.toLowerCase())
                || filename.endsWith(".png") || filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
            return extractImage(file);
        }

        throw new IllegalArgumentException("Unsupported file type. Please upload a PDF, PNG, JPG or JPEG file.");
    }

    private String extractPdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            String text = new PDFTextStripper().getText(document);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException(
                        "No readable text was found in this PDF. If it is scanned, upload an image or use a text-based PDF.");
            }
            return normalize(text);
        } catch (IOException ex) {
            throw new IllegalArgumentException("The PDF could not be read. Please upload a valid PDF file.");
        }
    }

    private String extractImage(MultipartFile file) throws IOException {
        Path tessData = resolveTessdata();
        Path trainedData = tessData.resolve("eng.traineddata");

        if (!Files.exists(trainedData)) {
            throw new IllegalArgumentException(
                    "Tesseract English language data was not found. Please install Tesseract OCR and make sure eng.traineddata exists inside the tessdata directory.");
        }

        BufferedImage image = ImageIO.read(file.getInputStream());
        if (image == null) {
            throw new IllegalArgumentException("The image could not be read. Please upload a valid PNG or JPG image.");
        }

        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessData.toString());
        tesseract.setLanguage("eng");

        try {
            String text = tesseract.doOCR(image);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("No readable text was found in the image.");
            }
            return normalize(text);
        } catch (TesseractException ex) {
            throw new IllegalArgumentException("OCR could not read this image. Try a clearer image with readable text.");
        } catch (java.lang.Error ex) {
            throw new IllegalArgumentException("OCR could not be initialized. Check the Tesseract installation and try again.");
        }
    }

    private Path resolveTessdata() {
        String prefix = System.getenv("TESSDATA_PREFIX");
        if (prefix != null && !prefix.isBlank()) {
            Path candidate = Path.of(prefix);
            if (Files.exists(candidate.resolve("eng.traineddata"))) {
                return candidate;
            }
            if (Files.exists(candidate.resolve("tessdata/eng.traineddata"))) {
                return candidate.resolve("tessdata");
            }
        }

        List<Path> candidates = List.of(
                Path.of("C:/Program Files/Tesseract-OCR/tessdata"),
                Path.of("C:/Program Files (x86)/Tesseract-OCR/tessdata"),
                Path.of("/usr/share/tesseract-ocr/5/tessdata"),
                Path.of("/usr/share/tesseract-ocr/4.00/tessdata"),
                Path.of("/usr/share/tesseract-ocr/tessdata")
        );

        return candidates.stream()
                .filter(path -> Files.exists(path.resolve("eng.traineddata")))
                .findFirst()
                .orElse(candidates.get(0));
    }

    private String normalize(String text) {
        return text.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace("\u0000", "")
                .trim();
    }
}
