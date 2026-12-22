
package com.ptit.ai_engine_service.service.diagnosis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.ptit.ai_engine_service.service.diagnosis.keyword.KeywordAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.layout.LayoutAnalyzer;

import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

@Component
public class CVAuditReportGenerator {

        private final ObjectMapper objectMapper;

        public CVAuditReportGenerator(ObjectMapper objectMapper) {
                this.objectMapper = objectMapper;
        }

        public ObjectNode generateReport(
                        KeywordAnalyzer.Result keywordResult,
                        LayoutAnalyzer.Result layoutResult,
                        JsonNode starResult) {

                if (keywordResult == null
                                || layoutResult == null
                                || starResult == null
                                || !starResult.isObject()) {

                        throw new IllegalArgumentException(
                                        "CV Diagnosis results must not be null.");
                }

                String starStatus = starResult.path("status").asText("");

                if (!starStatus.equals("COMPLETED")
                                && !starStatus.equals("INSUFFICIENT_DATA")) {

                        throw new IllegalStateException(
                                        "Invalid STAR analysis status.");
                }

                if (!starResult.path("entries").isArray()) {
                        throw new IllegalStateException(
                                        "STAR entries must be an array.");
                }

                ObjectNode report = objectMapper.createObjectNode();

                // 1. Tổng quan báo cáo
                ObjectNode summary = objectMapper.createObjectNode();

                summary.put("totalKeywords", keywordResult.totalKeywords());

                summary.put("matchedKeywords",
                                keywordResult.matchedKeywords().size());

                summary.put("missingKeywords",
                                keywordResult.missingKeywords().size());

                summary.put("unclearKeywords",
                                keywordResult.unclearKeywords().size());

                if (keywordResult.coveragePercent() == null) {
                        summary.putNull("keywordCoveragePercent");
                } else {
                        summary.put(
                                        "keywordCoveragePercent",
                                        keywordResult.coveragePercent());
                }

                summary.put(
                                "layoutScorePercent",
                                layoutResult.scorePercent());

                summary.put("starStatus", starStatus);

                summary.put(
                                "projectRelatedEntries",
                                starResult.path("projectRelatedEntries").asInt(0));

                // 2. Tạo danh sách đề xuất
                ArrayNode recommendations = objectMapper.createArrayNode();

                Set<String> uniqueRecommendations = new HashSet<>();

                // Keyword recommendations
                if (!keywordResult.hasJdKeywords()) {

                        addRecommendation(
                                        recommendations,
                                        uniqueRecommendations,
                                        "KEYWORD_ANALYSIS",
                                        null,
                                        "JD chưa có danh sách kỹ năng hợp lệ để đối chiếu. "
                                                        + "Cần kiểm tra dữ liệu JD đã chuẩn hóa.");

                } else {

                        // Từ khóa chưa tìm thấy trong CV.
                        for (String keyword : keywordResult.missingKeywords()) {

                                addRecommendation(
                                                recommendations,
                                                uniqueRecommendations,
                                                "KEYWORD_GAP",
                                                keyword,
                                                "Nếu bạn thực sự có kỹ năng " + keyword
                                                                + ", hãy bổ sung minh chứng cụ thể trong Skills, "
                                                                + "Projects hoặc Experience. "
                                                                + "Không thêm kỹ năng nếu chưa có năng lực thực tế.");
                        }

                        // Từ khóa đã xuất hiện nhưng chưa có
                        // ngữ cảnh minh chứng trong Projects hoặc Experience.
                        for (String keyword : keywordResult.unclearKeywords()) {

                                addRecommendation(
                                                recommendations,
                                                uniqueRecommendations,
                                                "KEYWORD_UNCLEAR",
                                                keyword,
                                                "CV đã đề cập đến " + keyword
                                                                + " nhưng chưa tìm thấy mô tả cụ thể về cách áp dụng "
                                                                + "trong phần mô tả dự án hoặc kinh nghiệm "
                                                                + "(Projects/Experience). "
                                                                + "Nếu có minh chứng thực tế, hãy bổ sung "
                                                                + "vai trò, cách áp dụng hoặc kết quả đạt được. "
                                                                + "Không tự tạo kinh nghiệm hoặc thành tích.");
                        }
                }

                // Layout recommendations
                for (String section : layoutResult.missingSections()) {

                        addRecommendation(
                                        recommendations,
                                        uniqueRecommendations,
                                        "LAYOUT",
                                        section,
                                        "CV chưa thể hiện nội dung trong section "
                                                        + section
                                                        + ". Nếu có thông tin phù hợp, hãy bổ sung section này.");
                }

                // STAR recommendations
                if (starStatus.equals("COMPLETED")) {

                        for (JsonNode entry : starResult.path("entries")) {

                                JsonNode analysis = entry.path("analysis");

                                if (!analysis.path("isProjectDescription")
                                                .asBoolean(false)) {
                                        continue;
                                }

                                String suggestion = analysis.path("suggestion")
                                                .asText("")
                                                .trim();

                                if (suggestion.isBlank()) {
                                        continue;
                                }

                                addRecommendation(
                                                recommendations,
                                                uniqueRecommendations,
                                                "STAR",
                                                entry.path("entryName").asText(""),
                                                suggestion);
                        }
                }

                // 3. Đóng gói các kết quả phân tích
                report.set("summary", summary);

                report.set(
                                "keywordAnalysis",
                                objectMapper.valueToTree(keywordResult));

                report.set(
                                "layoutAnalysis",
                                objectMapper.valueToTree(layoutResult));

                report.set(
                                "starAnalysis",
                                starResult.deepCopy());

                report.set("recommendations", recommendations);

                summary.put(
                                "recommendationCount",
                                recommendations.size());

                // 4. Kiểm tra cấu trúc báo cáo
                validateReport(report);

                return report;
        }

        private void addRecommendation(
                        ArrayNode recommendations,
                        Set<String> unique,
                        String category,
                        String item,
                        String message) {

                if (message == null || message.isBlank()) {
                        return;
                }

                String key = category + "|" + item + "|" + message;

                if (!unique.add(key)) {
                        return;
                }

                ObjectNode recommendation = objectMapper.createObjectNode();

                recommendation.put("category", category);

                if (item != null && !item.isBlank()) {
                        recommendation.put("item", item);
                }

                recommendation.put("message", message);

                recommendations.add(recommendation);
        }

        private void validateReport(ObjectNode report) {

                if (!report.path("summary").isObject()
                                || !report.path("keywordAnalysis").isObject()
                                || !report.path("layoutAnalysis").isObject()
                                || !report.path("starAnalysis").isObject()
                                || !report.path("recommendations").isArray()) {

                        throw new IllegalStateException(
                                        "CV Audit Report has an invalid structure.");
                }

                for (JsonNode item : report.path("recommendations")) {

                        if (!item.path("category").isTextual()
                                        || !item.path("message").isTextual()
                                        || item.path("message").asText().isBlank()) {

                                throw new IllegalStateException(
                                                "Invalid CV Audit recommendation.");
                        }
                }
        }
}
