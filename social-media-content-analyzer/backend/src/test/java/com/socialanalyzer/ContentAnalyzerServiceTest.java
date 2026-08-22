package com.socialanalyzer;

import com.socialanalyzer.service.ContentAnalyzerService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContentAnalyzerServiceTest {

    private final ContentAnalyzerService service = new ContentAnalyzerService();

    @Test
    void detectsCoreContentSignals() {
        String text = "Amazing launch! Follow us and share this update. #Java #Spring @team https://example.com";
        Map<String, Object> result = service.analyze(text);

        assertEquals(14, result.get("wordCount"));
        assertEquals(2, result.get("hashtagCount"));
        assertEquals(1, result.get("mentionCount"));
        assertEquals(1, result.get("linkCount"));
        assertEquals("Positive", result.get("sentiment"));
        assertEquals(true, result.get("callToActionDetected"));
    }

    @Test
    void emptyTextProducesZeroMetrics() {
        Map<String, Object> result = service.analyze("");
        assertEquals(0, result.get("wordCount"));
        assertEquals(0, result.get("engagementScore"));
        assertEquals(0, result.get("readabilityScore"));
    }
}
