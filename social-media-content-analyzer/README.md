# ContentLens — Social Media Content Analyzer

ContentLens is a Java 21 + Spring Boot application that accepts PDF and image uploads, extracts readable content with PDFBox or Tesseract OCR, calculates deterministic content metrics, and renders a responsive analytics dashboard.

## Architecture

Browser → `POST /api/analyze` → `AnalyzerController` → `DocumentExtractionService` → `ContentAnalyzerService` → JSON → Vanilla JavaScript dashboard.

No database and no authentication are used. Analysis history is intentionally stored in browser `localStorage`.

## Features

- PDF text extraction with Apache PDFBox
- PNG/JPG/JPEG OCR with Tess4J + Tesseract
- File type, MIME type and 10 MB validation
- Word, character, sentence and paragraph counts
- Hashtag, mention, link and emoji detection
- Reading-time estimate
- Deterministic sentiment classification
- Engagement, clarity and readability scores
- Content-quality grade
- CTA detection
- Dynamic recommendations
- Score-factor transparency
- Local analysis history with search and sorting
- Copy extracted text and recommendations
- Browser print-based report
- Dark mode
- Drag-and-drop upload
- Responsive and accessible UI

## Prerequisites

- Java 21
- Maven 3.9+
- Tesseract OCR for image analysis

## Tesseract on Windows

Install Tesseract and make sure this file exists:

`C:\Program Files\Tesseract-OCR\tessdata\eng.traineddata`

The application also checks:

`C:\Program Files (x86)\Tesseract-OCR\tessdata\eng.traineddata`

You can also configure `TESSDATA_PREFIX`. The application checks that environment variable before standard Windows locations.

Restart IntelliJ after changing environment variables if required.

## Run

From the `backend` directory:

```bash
mvn clean package
mvn spring-boot:run
```

Then open:

`http://localhost:8080`

Or run the packaged application:

```bash
java -jar target/social-media-content-analyzer-1.0.0.jar
```

## API

### POST `/api/analyze`

Content-Type: `multipart/form-data`

Parameter:

`file`

Example with curl:

```bash
curl -X POST http://localhost:8080/api/analyze -F "file=@marketing.png"
```

Successful responses contain the extracted text, metrics, scores, sentiment, detected entities, score factors and recommendations.

Errors use:

```json
{
  "message": "Human readable message"
}
```

## HTTP behavior

- `200` successful analysis
- `400` invalid or unreadable content
- `413` file over 10 MB
- `500` unexpected processing error

## Testing checklist

1. Text PDF
2. PNG with readable text
3. JPG with readable text
4. Invalid extension
5. File over 10 MB
6. Empty file
7. Scanned/image-only PDF
8. Clear image
9. Poor quality image
10. Long content
11. Short content
12. Hashtags
13. No hashtags
14. Mentions
15. No CTA
16. Positive text
17. Negative text
18. Neutral text
19. Multiple uploads
20. Mobile viewport
21. Dark mode
22. History
23. Copy
24. Print/download report
25. Clear history

## Important limitation

The sentiment and scoring logic is deterministic rule-based analysis. It is not a machine-learning model. This is intentional so the technical assessment can be explained clearly without claiming unsupported AI capabilities.

## GitHub

Do not commit generated files, IDE settings or uploaded documents. Recommended `.gitignore` entries:

```gitignore
target/
.idea/
*.iml
.vscode/
.DS_Store
```

## Deployment

Build with:

```bash
mvn clean package
```

Run with:

```bash
java -jar target/social-media-content-analyzer-1.0.0.jar
```

The deployment machine must have Tesseract OCR and `eng.traineddata` installed for image OCR to work.
