package com.ptit.ai_engine_service.service.diagnosis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.ptit.ai_engine_service.dto.request.CVDiagnosisRequest;
import com.ptit.ai_engine_service.service.diagnosis.keyword.KeywordAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.layout.LayoutAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.star.STARAnalyzer;
import com.ptit.ai_engine_service.service.normalization.skill.SkillDictionary;
import com.ptit.ai_engine_service.service.normalization.skill.SkillNormalizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CVDiagnosisServiceTest {

        private ObjectMapper objectMapper;
        private STARAnalyzer starAnalyzer;
        private CVDiagnosisService diagnosisService;

        @BeforeEach
        void setUp() throws Exception {

                objectMapper = new ObjectMapper();

                SkillDictionary skillDictionary = new SkillDictionary(objectMapper);

                SkillNormalizationService normalizationService = new SkillNormalizationService(skillDictionary);

                KeywordAnalyzer keywordAnalyzer = new KeywordAnalyzer(
                                objectMapper,
                                normalizationService,
                                skillDictionary);

                LayoutAnalyzer layoutAnalyzer = new LayoutAnalyzer(objectMapper);

                starAnalyzer = mock(STARAnalyzer.class);

                CVAuditReportGenerator reportGenerator = new CVAuditReportGenerator(objectMapper);

                diagnosisService = new CVDiagnosisService(
                                objectMapper,
                                keywordAnalyzer,
                                layoutAnalyzer,
                                starAnalyzer,
                                reportGenerator);
        }

        /**
         * Không có mô tả dự án hoặc kinh nghiệm.
         * Keyword và Layout vẫn phải hoạt động.
         */
        @Test
        void shouldGenerateReportWhenStarDataIsInsufficient()
                        throws Exception {

                String cvJson = """
                                {
                                    "summary": "Java Developer",
                                    "skills": [
                                        {"name": "Java"}
                                    ],
                                    "experience": [],
                                    "projects": [
                                        {
                                            "name": "Career Platform",
                                            "description": []
                                        }
                                    ],
                                    "education": []
                                }
                                """;

                JsonNode report = objectMapper.readTree(
                                diagnosisService.generateAuditReport(
                                                createRequest(cvJson)));

                assertEquals(
                                100.0,
                                report.path("keywordAnalysis")
                                                .path("coveragePercent").asDouble());

                assertEquals(
                                60.0,
                                report.path("layoutAnalysis")
                                                .path("scorePercent").asDouble());

                assertEquals(
                                "INSUFFICIENT_DATA",
                                report.path("starAnalysis")
                                                .path("status").asText());

                assertEquals(
                                0,
                                report.path("starAnalysis")
                                                .path("totalEntriesAnalyzed").asInt());

                assertTrue(report.path("recommendations").isArray());

                // Kiểm tra từ khóa chưa có ngữ cảnh minh chứng.
                assertEquals(
                                1,
                                report.path("summary")
                                                .path("unclearKeywords").asInt());

                assertEquals(
                                "Java",
                                report.path("keywordAnalysis")
                                                .path("unclearKeywords")
                                                .get(0).asText());

                // Kiểm tra đề xuất cải thiện keyword chưa rõ ràng.
                boolean hasUnclearRecommendation = false;

                for (JsonNode recommendation : report.path("recommendations")) {

                        if ("KEYWORD_UNCLEAR".equals(
                                        recommendation.path("category").asText())
                                        && "Java".equals(
                                                        recommendation.path("item").asText())) {

                                hasUnclearRecommendation = true;
                                break;
                        }
                }

                assertTrue(hasUnclearRecommendation);

                // STAR INSUFFICIENT_DATA không được tạo STAR recommendation.
                for (JsonNode recommendation : report.path("recommendations")) {
                        assertNotEquals(
                                        "STAR",
                                        recommendation.path("category").asText());
                }

                // Kiểm tra số lượng recommendation.
                assertEquals(
                                report.path("recommendations").size(),
                                report.path("summary")
                                                .path("recommendationCount").asInt());

                verifyNoInteractions(starAnalyzer);

        }

        /**
         * Phân tích cả Projects và Experience.
         * Kiểm tra ngữ cảnh được truyền đến STARAnalyzer.
         */
        @Test
        void shouldAnalyzeProjectsAndExperienceWithContext()
                        throws Exception {

                String cvJson = """
                                {
                                    "skills": [
                                        {"name": "Java"}
                                    ],
                                    "projects": [
                                        {
                                            "name": "Career Platform",
                                            "role": "Backend Developer",
                                            "description": [
                                                "Developed REST APIs"
                                            ]
                                        }
                                    ],
                                    "experience": [
                                        {
                                            "company": "ABC Company",
                                            "position": "Backend Intern",
                                            "description": [
                                                "Implemented an order system"
                                            ]
                                        }
                                    ]
                                }
                                """;

                when(starAnalyzer.analyze(
                                anyString(),
                                any(JsonNode.class)))
                                .thenReturn(createProjectStarResult());

                JsonNode report = objectMapper.readTree(
                                diagnosisService.generateAuditReport(
                                                createRequest(cvJson)));

                JsonNode starResult = report.path("starAnalysis");

                assertEquals(
                                "COMPLETED",
                                starResult.path("status").asText());

                assertEquals(
                                2,
                                starResult.path("totalEntriesAnalyzed").asInt());

                assertEquals(
                                2,
                                starResult.path("projectRelatedEntries").asInt());

                assertEquals(
                                0,
                                starResult.path("nonProjectEntries").asInt());

                assertEquals(
                                "Projects",
                                starResult.path("entries")
                                                .get(0).path("section").asText());

                assertEquals(
                                "Experience",
                                starResult.path("entries")
                                                .get(1).path("section").asText());

                verify(starAnalyzer).analyze(
                                eq("Projects"),
                                argThat(entry -> "Career Platform".equals(
                                                entry.path("name").asText())
                                                && "Backend Developer".equals(
                                                                entry.path("role").asText())
                                                && entry.path("description").isArray()));

                verify(starAnalyzer).analyze(
                                eq("Experience"),
                                argThat(entry -> "ABC Company".equals(
                                                entry.path("company").asText())
                                                && "Backend Intern".equals(
                                                                entry.path("position").asText())
                                                && entry.path("description").isArray()));

                // Kiểm tra STAR recommendation được đưa vào báo cáo.
                JsonNode recommendations = report.path("recommendations");

                assertTrue(recommendations.isArray());

                boolean hasStarRecommendation = false;

                for (JsonNode recommendation : recommendations) {

                        if ("STAR".equals(
                                        recommendation.path("category").asText())
                                        && "Bổ sung kết quả thực tế nếu có.".equals(
                                                        recommendation.path("message").asText())) {

                                hasStarRecommendation = true;
                                break;
                        }
                }

                assertTrue(
                                hasStarRecommendation,
                                "STAR suggestion phải xuất hiện trong recommendations.");

                // Kiểm tra recommendationCount chính xác.
                assertEquals(
                                recommendations.size(),
                                report.path("summary")
                                                .path("recommendationCount").asInt());

                verifyNoMoreInteractions(starAnalyzer);
        }

        /**
         * Experience có nội dung nhưng không liên quan
         * đến dự án thì không tính là STAR hợp lệ.
         */
        @Test
        void shouldHandleNonProjectExperience()
                        throws Exception {

                String cvJson = """
                                {
                                    "skills": [
                                        {"name": "Java"}
                                    ],
                                    "projects": [],
                                    "experience": [
                                        {
                                            "company": "ABC Company",
                                            "position": "Intern",
                                            "description": [
                                                "Attended daily meetings"
                                            ]
                                        }
                                    ]
                                }
                                """;

                JsonNode nonProjectResult = objectMapper.readTree("""
                                {
                                    "isProjectDescription": false,
                                    "scopeComment": "Không phải mô tả dự án.",
                                    "situation": null,
                                    "task": null,
                                    "action": null,
                                    "result": null,
                                    "suggestion": ""
                                }
                                """);

                when(starAnalyzer.analyze(
                                eq("Experience"),
                                any(JsonNode.class)))
                                .thenReturn(nonProjectResult);

                JsonNode report = objectMapper.readTree(
                                diagnosisService.generateAuditReport(
                                                createRequest(cvJson)));

                JsonNode starResult = report.path("starAnalysis");

                assertEquals(
                                "INSUFFICIENT_DATA",
                                starResult.path("status").asText());

                assertEquals(
                                1,
                                starResult.path("totalEntriesAnalyzed").asInt());

                assertEquals(
                                0,
                                starResult.path("projectRelatedEntries").asInt());

                assertEquals(
                                1,
                                starResult.path("nonProjectEntries").asInt());

                assertEquals(
                                100.0,
                                report.path("keywordAnalysis")
                                                .path("coveragePercent").asDouble());
        }

        /**
         * STAR phát sinh lỗi thực sự thì không được
         * trả về báo cáo hoàn thành giả.
         */
        @Test
        void shouldPropagateStarAnalysisFailure() {

                String cvJson = """
                                {
                                    "projects": [
                                        {
                                            "name": "Career Platform",
                                            "description": [
                                                "Developed REST APIs"
                                            ]
                                        }
                                    ]
                                }
                                """;

                when(starAnalyzer.analyze(
                                anyString(),
                                any(JsonNode.class)))
                                .thenThrow(new IllegalStateException(
                                                "Invalid STAR response"));

                IllegalStateException exception = assertThrows(
                                IllegalStateException.class,
                                () -> diagnosisService.generateAuditReport(
                                                createRequest(cvJson)));

                assertEquals(
                                "Invalid STAR response",
                                exception.getMessage());
        }

        /**
         * Tạo request kiểm thử độc lập với Database.
         */
        private CVDiagnosisRequest createRequest(String cvJson) {

                String jdJson = """
                                {
                                    "skills": [
                                        {
                                            "name": "Java",
                                            "category": "PROGRAMMING_LANGUAGE"
                                        }
                                    ]
                                }
                                """;

                return new CVDiagnosisRequest(
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                UUID.randomUUID(),
                                cvJson,
                                jdJson);
        }

        /**
         * Mô phỏng một phản hồi STAR hợp lệ.
         */
        private JsonNode createProjectStarResult()
                        throws Exception {

                return objectMapper.readTree("""
                                {
                                    "isProjectDescription": true,
                                    "scopeComment": "Mô tả dự án phù hợp.",
                                    "situation": {
                                        "status": "partial",
                                        "comment": "Bối cảnh chưa đầy đủ."
                                    },
                                    "task": {
                                        "status": "present",
                                        "comment": "Có nhiệm vụ cụ thể."
                                    },
                                    "action": {
                                        "status": "present",
                                        "comment": "Có hành động thực hiện."
                                    },
                                    "result": {
                                        "status": "missing",
                                        "comment": "Chưa mô tả kết quả."
                                    },
                                    "suggestion": "Bổ sung kết quả thực tế nếu có."
                                }
                                """);
        }
}