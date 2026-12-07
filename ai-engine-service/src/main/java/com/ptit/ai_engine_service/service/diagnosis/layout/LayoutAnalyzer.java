
package com.ptit.ai_engine_service.service.diagnosis.layout;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class LayoutAnalyzer {

    private static final int TOTAL_SECTIONS = 5;

    private final ObjectMapper objectMapper;

    public LayoutAnalyzer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Result analyze(String normalizedCvJson) {

        if (normalizedCvJson == null || normalizedCvJson.isBlank()) {
            throw new IllegalArgumentException(
                    "Normalized CV must not be empty.");
        }

        JsonNode cv;

        try {
            cv = objectMapper.readTree(normalizedCvJson);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                    "Normalized CV is not valid JSON.",
                    exception);
        }

        if (cv == null || !cv.isObject()) {
            throw new IllegalArgumentException(
                    "Normalized CV must be a JSON object.");
        }

        List<SectionStatus> sections = new ArrayList<>();

        // 1. Kiểm tra Summary.
        sections.add(new SectionStatus(
                "Summary",
                hasContent(cv.get("summary"))));

        // 2. Kiểm tra Skills.
        // Phải có tên kỹ năng, không chỉ có thông tin cấp độ.
        sections.add(new SectionStatus(
                "Skills",
                hasArrayContent(
                        cv.get("skills"),
                        "name")));

        // 3. Kiểm tra Experience.
        sections.add(new SectionStatus(
                "Experience",
                hasArrayContent(
                        cv.get("experience"),
                        "company",
                        "position",
                        "employmentType",
                        "startDate",
                        "endDate",
                        "description",
                        "technologies")));

        // 4. Kiểm tra Projects.
        // Cần có nội dung nhận diện hoặc mô tả dự án.
        // Không tính section chỉ chứa URL hoặc mốc thời gian.
        sections.add(new SectionStatus(
                "Projects",
                hasArrayContent(
                        cv.get("projects"),
                        "name",
                        "role",
                        "description",
                        "technologies")));

        // 5. Kiểm tra Education.
        sections.add(new SectionStatus(
                "Education",
                hasArrayContent(
                        cv.get("education"),
                        "school",
                        "degree",
                        "major",
                        "startDate",
                        "endDate",
                        "gpa",
                        "details")));

        // Đếm số section đã xuất hiện.
        int presentCount = (int) sections.stream()
                .filter(SectionStatus::present)
                .count();

        // Xác định các section còn thiếu.
        List<String> missingSections = sections.stream()
                .filter(section -> !section.present())
                .map(SectionStatus::sectionName)
                .toList();

        // Tính Readability & Layout Score.
        double score = (double) presentCount
                / TOTAL_SECTIONS * 100.0;

        score = Math.round(score * 100.0) / 100.0;

        return new Result(
                TOTAL_SECTIONS,
                presentCount,
                score,
                List.copyOf(sections),
                List.copyOf(missingSections));
    }

    /**
     * Kiểm tra một section dạng danh sách
     * có ít nhất một phần tử chứa dữ liệu thực tế.
     */
    private boolean hasArrayContent(
            JsonNode array,
            String... fields) {

        if (array == null || !array.isArray()) {
            return false;
        }

        for (JsonNode item : array) {

            if (!item.isObject()) {
                continue;
            }

            for (String field : fields) {

                if (hasContent(item.get(field))) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Kiểm tra dữ liệu có thực sự tồn tại hay không.
     */
    private boolean hasContent(JsonNode node) {

        if (node == null || node.isNull()
                || node.isMissingNode()) {
            return false;
        }

        if (node.isTextual()) {
            return !node.asText().isBlank();
        }

        if (node.isArray()) {
            for (JsonNode item : node) {
                if (hasContent(item)) {
                    return true;
                }
            }
            return false;
        }

        if (node.isObject()) {
            var fields = node.elements();

            while (fields.hasNext()) {
                if (hasContent(fields.next())) {
                    return true;
                }
            }

            return false;
        }

        return node.isNumber() || node.isBoolean();
    }

    public record SectionStatus(
            String sectionName,
            boolean present) {
    }

    public record Result(
            int totalSections,
            int presentSections,
            double scorePercent,
            List<SectionStatus> sections,
            List<String> missingSections) {
    }
}
