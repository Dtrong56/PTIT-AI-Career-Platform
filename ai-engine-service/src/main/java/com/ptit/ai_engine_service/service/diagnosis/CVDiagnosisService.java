
package com.ptit.ai_engine_service.service.diagnosis;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.ptit.ai_engine_service.dto.request.CVDiagnosisRequest;
import com.ptit.ai_engine_service.service.diagnosis.keyword.KeywordAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.layout.LayoutAnalyzer;
import com.ptit.ai_engine_service.service.diagnosis.star.STARAnalyzer;

import org.springframework.stereotype.Service;

@Service
public class CVDiagnosisService {

    private final ObjectMapper objectMapper;
    private final KeywordAnalyzer keywordAnalyzer;
    private final LayoutAnalyzer layoutAnalyzer;
    private final STARAnalyzer starAnalyzer;
    private final CVAuditReportGenerator auditReportGenerator;

    public CVDiagnosisService(
            ObjectMapper objectMapper,
            KeywordAnalyzer keywordAnalyzer,
            LayoutAnalyzer layoutAnalyzer,
            STARAnalyzer starAnalyzer,
            CVAuditReportGenerator auditReportGenerator) {

        this.objectMapper = objectMapper;
        this.keywordAnalyzer = keywordAnalyzer;
        this.layoutAnalyzer = layoutAnalyzer;
        this.starAnalyzer = starAnalyzer;
        this.auditReportGenerator = auditReportGenerator;
    }

    /**
     * Điều phối toàn bộ quy trình CV Diagnosis.
     *
     * @param request dữ liệu CV và JD nhận từ Core Platform.
     * @return báo cáo CV Diagnosis dưới dạng JSON String.
     */
    public String generateAuditReport(CVDiagnosisRequest request) {

        // 1. Kiểm tra request.
        validateRequest(request);

        // 2. Đọc và kiểm tra Structured CV / JD.
        JsonNode structuredCv = parseJsonObject(
                request.structuredCv(),
                "Structured CV");

        JsonNode structuredJd = parseJsonObject(
                request.structuredJd(),
                "Structured JD");

        JsonNode projects = getOptionalArray(
                structuredCv,
                "projects");

        JsonNode experiences = getOptionalArray(
                structuredCv,
                "experience");

        if (!structuredJd.path("skills").isArray()) {
            throw new IllegalArgumentException(
                    "JD skills must be an array.");
        }

        // 3. Phân tích Keyword Coverage.
        KeywordAnalyzer.Result keywordResult = keywordAnalyzer.analyze(
                request.structuredCv(),
                request.structuredJd());

        // 4. Phân tích Readability & Layout.
        LayoutAnalyzer.Result layoutResult = layoutAnalyzer.analyze(
                request.structuredCv());

        // 5. Phân tích STAR cho Projects và Experience.
        ArrayNode starEntries = objectMapper.createArrayNode();

        starEntries.addAll(
                analyzeSection(
                        "Projects",
                        projects));

        starEntries.addAll(
                analyzeSection(
                        "Experience",
                        experiences));

        // 6. Tổng hợp kết quả STAR.
        int projectRelatedEntries = 0;

        for (JsonNode entry : starEntries) {

            if (entry.path("analysis")
                    .path("isProjectDescription")
                    .asBoolean(false)) {

                projectRelatedEntries++;
            }
        }

        ObjectNode starResult = objectMapper.createObjectNode();

        boolean insufficientData = projectRelatedEntries == 0;

        starResult.put(
                "status",
                insufficientData
                        ? "INSUFFICIENT_DATA"
                        : "COMPLETED");

        starResult.put(
                "totalEntriesAnalyzed",
                starEntries.size());

        starResult.put(
                "projectRelatedEntries",
                projectRelatedEntries);

        starResult.put(
                "nonProjectEntries",
                starEntries.size() - projectRelatedEntries);

        starResult.set("entries", starEntries);

        if (starEntries.isEmpty()) {

            starResult.put(
                    "message",
                    "Không tìm thấy mô tả có nội dung trong Projects hoặc Experience.");

        } else if (insufficientData) {

            starResult.put(
                    "message",
                    "Đã phân tích các mô tả nhưng chưa xác định được nội dung dự án phù hợp với STAR.");

        } else {

            starResult.put(
                    "message",
                    "Đã hoàn thành phân tích STAR cho các mô tả dự án phù hợp.");
        }

        // 7. Tổng hợp CV Audit Report.
        ObjectNode auditReport = auditReportGenerator.generateReport(
                keywordResult,
                layoutResult,
                starResult);

        // 8. Chuyển báo cáo thành JSON String.
        try {

            return objectMapper.writeValueAsString(auditReport);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Failed to generate CV Diagnosis audit report.",
                    exception);
        }
    }

    /**
     * Kiểm tra request đầu vào.
     */
    private void validateRequest(CVDiagnosisRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "CV Diagnosis request must not be null.");
        }

        if (request.diagnosisId() == null
                || request.cvId() == null
                || request.jdId() == null) {

            throw new IllegalArgumentException(
                    "Diagnosis ID, CV ID and JD ID must not be null.");
        }

        if (request.structuredCv() == null
                || request.structuredCv().isBlank()) {

            throw new IllegalArgumentException(
                    "Structured CV must not be empty.");
        }

        if (request.structuredJd() == null
                || request.structuredJd().isBlank()) {

            throw new IllegalArgumentException(
                    "Structured JD must not be empty.");
        }
    }

    /**
     * Parse JSON và kiểm tra root phải là Object.
     */
    private JsonNode parseJsonObject(
            String json,
            String fieldName) {

        try {

            JsonNode node = objectMapper.readTree(json);

            if (node == null || !node.isObject()) {
                throw new IllegalArgumentException(
                        fieldName + " must be a JSON object.");
            }

            return node;

        } catch (JsonProcessingException exception) {

            throw new IllegalArgumentException(
                    fieldName + " is not valid JSON.",
                    exception);
        }
    }

    /**
     * Kiểm tra các section cần thiết cho STAR Analysis.
     */
    private JsonNode getOptionalArray(
            JsonNode parent,
            String fieldName) {

        JsonNode value = parent.get(fieldName);

        if (value == null || value.isNull()) {
            return objectMapper.createArrayNode();
        }

        if (!value.isArray()) {
            throw new IllegalArgumentException(
                    "CV " + fieldName + " must be an array.");
        }

        return value;
    }

    /**
     * Phân tích tất cả entry trong một section.
     */
    private ArrayNode analyzeSection(
            String sectionName,
            JsonNode entries) {

        if (entries == null || !entries.isArray()) {
            throw new IllegalArgumentException(
                    sectionName + " must be an array.");
        }

        ArrayNode results = objectMapper.createArrayNode();

        for (int index = 0; index < entries.size(); index++) {

            JsonNode entry = entries.get(index);

            if (!entry.isObject()) {
                throw new IllegalArgumentException(
                        "Invalid CV entry in "
                                + sectionName
                                + " at index "
                                + index);
            }

            // Chỉ phân tích khi có mô tả thực tế.
            if (!hasDescriptionContent(entry)) {
                continue;
            }

            // Gửi nội dung mô tả và ngữ cảnh liên quan
            // để STAR Analysis đánh giá chính xác hơn.
            ObjectNode starInput = objectMapper.createObjectNode();

            String[] contextFields = {
                    "name",
                    "role",
                    "company",
                    "position"
            };

            for (String field : contextFields) {

                JsonNode value = entry.get(field);

                if (value != null
                        && value.isTextual()
                        && !value.asText().isBlank()) {

                    starInput.set(field, value.deepCopy());
                }
            }

            starInput.set(
                    "description",
                    entry.path("description").deepCopy());

            // Gọi Gemini thông qua STARAnalyzer.
            JsonNode starAnalysis = starAnalyzer.analyze(
                    sectionName,
                    starInput);

            ObjectNode entryResult = objectMapper.createObjectNode();

            entryResult.put("section", sectionName);
            entryResult.put("index", index);

            entryResult.put(
                    "entryName",
                    resolveEntryName(
                            sectionName,
                            entry,
                            index));

            entryResult.set("analysis", starAnalysis);

            results.add(entryResult);
        }

        return results;
    }

    /**
     * Xác định tên của Project hoặc Experience.
     */
    private String resolveEntryName(
            String sectionName,
            JsonNode entry,
            int index) {

        if ("Projects".equals(sectionName)) {

            String name = entry.path("name").asText("");

            if (!name.isBlank()) {
                return name;
            }

            String role = entry.path("role").asText("");

            if (!role.isBlank()) {
                return role;
            }
        }

        if ("Experience".equals(sectionName)) {

            String position = entry.path("position").asText("");
            String company = entry.path("company").asText("");

            if (!position.isBlank() && !company.isBlank()) {
                return position + " - " + company;
            }

            if (!position.isBlank()) {
                return position;
            }

            if (!company.isBlank()) {
                return company;
            }
        }

        return sectionName + " #" + (index + 1);
    }

    /**
     * Kiểm tra entry có dữ liệu thực tế hay không.
     */
    private boolean hasDescriptionContent(JsonNode entry) {

        JsonNode descriptions = entry.path("description");

        if (!descriptions.isArray()) {
            return false;
        }

        for (JsonNode description : descriptions) {

            if (description.isTextual()
                    && !description.asText().isBlank()) {

                return true;
            }
        }

        return false;
    }
}
