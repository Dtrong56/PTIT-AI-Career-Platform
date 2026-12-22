
package com.ptit.ai_engine_service.service.diagnosis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.ptit.ai_engine_service.service.diagnosis.keyword.KeywordAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.layout.LayoutAnalyzer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CVAuditReportGeneratorTest {

    private ObjectMapper objectMapper;
    private CVAuditReportGenerator reportGenerator;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        reportGenerator = new CVAuditReportGenerator(objectMapper);
    }

    @Test
    void shouldGenerateSummaryAndIncludeAnalysisResults() throws Exception {

        var keywordResult = sampleKeywordResult();
        var layoutResult = sampleLayoutResult();

        JsonNode starResult = objectMapper.readTree("""
                {
                    "status": "COMPLETED",
                    "projectRelatedEntries": 2,
                    "entries": []
                }
                """);

        ObjectNode report = reportGenerator.generateReport(
                keywordResult,
                layoutResult,
                starResult);

        JsonNode summary = report.path("summary");

        assertEquals(3, summary.path("totalKeywords").asInt());
        assertEquals(1, summary.path("matchedKeywords").asInt());
        assertEquals(1, summary.path("missingKeywords").asInt());
        assertEquals(1, summary.path("unclearKeywords").asInt());

        assertEquals(
                66.67,
                summary.path("keywordCoveragePercent").asDouble(),
                0.001);

        assertEquals(
                80.0,
                summary.path("layoutScorePercent").asDouble());

        assertEquals("COMPLETED", summary.path("starStatus").asText());

        assertTrue(report.path("keywordAnalysis").isObject());
        assertTrue(report.path("layoutAnalysis").isObject());
        assertTrue(report.path("starAnalysis").isObject());
        assertTrue(report.path("recommendations").isArray());
    }

    @Test
    void shouldGenerateKeywordGapAndUnclearRecommendations()
            throws Exception {

        JsonNode starResult = objectMapper.readTree("""
                {
                    "status": "INSUFFICIENT_DATA",
                    "projectRelatedEntries": 0,
                    "entries": []
                }
                """);

        ObjectNode report = reportGenerator.generateReport(
                sampleKeywordResult(),
                sampleLayoutResult(),
                starResult);

        JsonNode gapRecommendation = findRecommendation(
                report, "KEYWORD_GAP", "Python");

        JsonNode unclearRecommendation = findRecommendation(
                report, "KEYWORD_UNCLEAR", "React");

        assertNotNull(gapRecommendation);
        assertNotNull(unclearRecommendation);

        assertTrue(
                gapRecommendation.path("message")
                        .asText().contains("Python"));

        assertTrue(
                unclearRecommendation.path("message")
                        .asText().contains("React"));
    }

    @Test
    void shouldGenerateLayoutRecommendationForMissingSection()
            throws Exception {

        JsonNode starResult = objectMapper.readTree("""
                {
                    "status": "INSUFFICIENT_DATA",
                    "projectRelatedEntries": 0,
                    "entries": []
                }
                """);

        ObjectNode report = reportGenerator.generateReport(
                sampleKeywordResult(),
                sampleLayoutResult(),
                starResult);

        JsonNode recommendation = findRecommendation(
                report, "LAYOUT", "Education");

        assertNotNull(recommendation);

        assertTrue(
                recommendation.path("message")
                        .asText().contains("Education"));
    }

    @Test
    void shouldGenerateStarRecommendationOnlyForProjectDescription()
            throws Exception {

        JsonNode starResult = objectMapper.readTree("""
                {
                    "status": "COMPLETED",
                    "projectRelatedEntries": 1,
                    "entries": [
                        {
                            "entryName": "Career Platform",
                            "analysis": {
                                "isProjectDescription": true,
                                "suggestion": "Add measurable project results."
                            }
                        },
                        {
                            "entryName": "Internship",
                            "analysis": {
                                "isProjectDescription": false,
                                "suggestion": "This suggestion should be ignored."
                            }
                        }
                    ]
                }
                """);

        var keywordResult = new KeywordAnalyzer.Result(
                1,
                List.of("Java"),
                List.of(),
                List.of(),
                100.0,
                true);

        var layoutResult = new LayoutAnalyzer.Result(
                5,
                5,
                100.0,
                List.of(),
                List.of());

        ObjectNode report = reportGenerator.generateReport(
                keywordResult,
                layoutResult,
                starResult);

        JsonNode starRecommendation = findRecommendation(
                report, "STAR", "Career Platform");

        JsonNode ignoredRecommendation = findRecommendation(
                report, "STAR", "Internship");

        assertNotNull(starRecommendation);
        assertNull(ignoredRecommendation);

        assertEquals(
                "Add measurable project results.",
                starRecommendation.path("message").asText());
    }

    @Test
    void shouldRejectInvalidStarStatus() throws Exception {

        JsonNode starResult = objectMapper.readTree("""
                {
                    "status": "FAILED",
                    "projectRelatedEntries": 0,
                    "entries": []
                }
                """);

        assertThrows(
                IllegalStateException.class,
                () -> reportGenerator.generateReport(
                        sampleKeywordResult(),
                        sampleLayoutResult(),
                        starResult));
    }

    private KeywordAnalyzer.Result sampleKeywordResult() {

        return new KeywordAnalyzer.Result(
                3,
                List.of("Java"),
                List.of("Python"),
                List.of("React"),
                66.67,
                true);
    }

    private LayoutAnalyzer.Result sampleLayoutResult() {

        return new LayoutAnalyzer.Result(
                5,
                4,
                80.0,
                List.of(
                        new LayoutAnalyzer.SectionStatus("Summary", true)),
                List.of("Education"));
    }

    private JsonNode findRecommendation(
            ObjectNode report,
            String category,
            String item) {

        for (JsonNode recommendation : report.path("recommendations")) {

            if (category.equals(
                    recommendation.path("category").asText())
                    && item.equals(
                            recommendation.path("item").asText())) {

                return recommendation;
            }
        }

        return null;
    }
}
