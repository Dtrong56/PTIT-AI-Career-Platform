
package com.ptit.ai_engine_service.service.diagnosis.keyword;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ptit.ai_engine_service.service.normalization.skill.SkillNormalizationService;
import com.ptit.ai_engine_service.service.normalization.skill.SkillDictionary;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class KeywordAnalyzer {

    private final ObjectMapper objectMapper;
    private final SkillNormalizationService skillNormalizationService;
    private final SkillDictionary skillDictionary;

    public KeywordAnalyzer(
            ObjectMapper objectMapper,
            SkillNormalizationService skillNormalizationService,
            SkillDictionary skillDictionary) {

        this.objectMapper = objectMapper;
        this.skillNormalizationService = skillNormalizationService;
        this.skillDictionary = skillDictionary;
    }

    public Result analyze(
            String structuredCv,
            String structuredJd) {

        try {

            JsonNode cv = objectMapper.readTree(structuredCv);
            JsonNode jd = objectMapper.readTree(structuredJd);

            if (cv == null || !cv.isObject()
                    || jd == null || !jd.isObject()) {

                throw new IllegalArgumentException(
                        "Structured CV and JD must be JSON objects.");
            }

            // 1. Lấy danh sách kỹ năng đã chuẩn hóa từ JD.
            JsonNode jdSkills = jd.path("skills");

            if (!jdSkills.isArray()) {

                throw new IllegalArgumentException(
                        "JD skills must be an array.");
            }

            Map<String, String> keywords = new LinkedHashMap<>();

            for (JsonNode skill : jdSkills) {

                if (!skill.isObject()) {
                    continue;
                }

                String name = skill.path("name")
                        .asText("")
                        .trim();

                if (name.isBlank()) {
                    continue;
                }

                String category = skill.path("category")
                        .asText("OTHER");

                var normalized = skillNormalizationService.normalize(
                        name,
                        category);

                if (normalized == null
                        || normalized.name() == null
                        || normalized.name().isBlank()) {

                    continue;
                }

                String keyword = normalized.name().trim();

                keywords.putIfAbsent(
                        keyword.toLowerCase(Locale.ROOT),
                        keyword);
            }

            // 2. JD không có keyword hợp lệ.
            if (keywords.isEmpty()) {

                return new Result(
                        0,
                        List.of(),
                        List.of(),
                        List.of(),
                        null,
                        false);
            }

            // 3. Chỉ lấy giá trị nội dung từ Structured CV.
            // Không đưa tên các trường JSON vào nội dung tìm kiếm.
            // Không sử dụng thông tin cá nhân.
            List<String> searchableContent = new ArrayList<>();

            appendTextValues(cv, searchableContent);

            // Thu thập ngữ cảnh sử dụng kỹ năng
            // trong Projects và Experience.
            List<String> evidenceContent = new ArrayList<>();

            appendEvidenceValues(
                    cv.path("projects"),
                    evidenceContent);

            appendEvidenceValues(
                    cv.path("experience"),
                    evidenceContent);

            List<String> matchedKeywords = new ArrayList<>();
            List<String> missingKeywords = new ArrayList<>();
            List<String> unclearKeywords = new ArrayList<>();

            // 4. Đối chiếu từng keyword JD với CV.
            for (String keyword : keywords.values()) {

                boolean matched = searchableContent.stream()
                        .anyMatch(text -> containsSkill(text, keyword));

                if (!matched) {

                    missingKeywords.add(keyword);

                    continue;
                }

                matchedKeywords.add(keyword);

                // Kiểm tra keyword có xuất hiện trong
                // ngữ cảnh Projects hoặc Experience không.
                boolean hasEvidence = evidenceContent.stream()
                        .anyMatch(text -> containsSkill(text, keyword));

                if (!hasEvidence) {

                    unclearKeywords.add(keyword);
                }
            }

            // 5. Tính Keyword Coverage.
            int totalKeywords = keywords.size();

            double coverage = (double) matchedKeywords.size()
                    / totalKeywords * 100.0;

            coverage = Math.round(coverage * 100.0) / 100.0;

            return new Result(
                    totalKeywords,
                    List.copyOf(matchedKeywords),
                    List.copyOf(missingKeywords),
                    List.copyOf(unclearKeywords),
                    coverage,
                    true);

        } catch (IllegalArgumentException exception) {

            throw exception;

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Failed to analyze CV keywords.",
                    exception);
        }
    }

    /**
     * Thu thập nội dung văn bản từ JSON.
     *
     * Chỉ lấy giá trị của các trường.
     * Không lấy tên field.
     * Bỏ qua personalInfo.
     */
    private void appendTextValues(
            JsonNode node,
            List<String> target) {

        if (node == null || node.isNull()) {
            return;
        }

        // Trường văn bản.
        if (node.isTextual()) {

            String value = node.asText();
            if (!value.isBlank()) {
                target.add(value.trim());
            }

            return;
        }

        // Trường dạng danh sách.
        if (node.isArray()) {

            for (JsonNode item : node) {

                appendTextValues(item, target);
            }

            return;
        }

        // Trường dạng object.
        if (node.isObject()) {

            var fields = node.fields();

            while (fields.hasNext()) {

                var field = fields.next();

                // Không sử dụng thông tin cá nhân và metadata
                // phân loại kỹ năng làm bằng chứng đối chiếu keyword.
                String fieldName = field.getKey();

                if ("personalInfo".equalsIgnoreCase(fieldName)
                        || "category".equalsIgnoreCase(fieldName)
                        || "level".equalsIgnoreCase(fieldName)) {
                    continue;
                }

                appendTextValues(
                        field.getValue(),
                        target);
            }
        }
    }

    /**
     * Thu thập ngữ cảnh thể hiện kỹ năng
     * trong phần mô tả và công nghệ của
     * Projects hoặc Experience.
     *
     * Không sử dụng tên công ty, tên dự án
     * hoặc thông tin phân loại làm minh chứng.
     */
    private void appendEvidenceValues(
            JsonNode entries,
            List<String> target) {

        if (entries == null || !entries.isArray()) {
            return;
        }

        for (JsonNode entry : entries) {

            if (!entry.isObject()) {
                continue;
            }

            appendTextValues(
                    entry.path("description"),
                    target);

            appendTextValues(
                    entry.path("technologies"),
                    target);
        }
    }

    /**
     * Kiểm tra kỹ năng trong CV bằng tên chuẩn và các bí danh
     * được khai báo trong SkillDictionary.
     */
    private boolean containsSkill(
            String cvText,
            String keyword) {

        var skillEntry = skillDictionary.find(keyword);

        // Không có trong từ điển thì chỉ kiểm tra tên keyword.
        if (skillEntry == null) {
            return containsKeyword(cvText, keyword);
        }

        // Ưu tiên kiểm tra tên chuẩn.
        if (containsKeyword(cvText, skillEntry.name())) {
            return true;
        }

        // Kiểm tra các bí danh của kỹ năng.
        if (skillEntry.aliases() == null) {
            return false;
        }

        for (String alias : skillEntry.aliases()) {

            if (alias == null || alias.isBlank()) {
                continue;
            }

            /*
             * "Spring" là bí danh của "Spring Framework",
             * nhưng không được nhận nhầm "Spring Boot"
             * hoặc "Spring Cloud".
             */
            if ("Spring Framework".equalsIgnoreCase(skillEntry.name())
                    && "Spring".equalsIgnoreCase(alias)) {

                String springPattern = "(?iu)(?<![\\p{L}\\p{N}])Spring"
                        + "(?![\\p{L}\\p{N}])"
                        + "(?!\\s+(?:Boot|Cloud)\\b)";

                if (Pattern.compile(springPattern)
                        .matcher(cvText)
                        .find()) {

                    return true;
                }

                continue;
            }

            if (containsKeyword(cvText, alias)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Kiểm tra keyword có xuất hiện trong nội dung CV hay không.
     *
     * Không nhận nhầm một phần của từ khác.
     * Không phân biệt chữ hoa và chữ thường.
     * Hỗ trợ ký tự Unicode.
     */
    private boolean containsKeyword(
            String cvText,
            String keyword) {

        String rightBoundary = "(?![\\p{L}\\p{N}])";

        /*
         * Không để kỹ năng "C" nhận nhầm từ "C++" hoặc "C#".
         */
        if ("C".equalsIgnoreCase(keyword.trim())) {
            rightBoundary = "(?![\\p{L}\\p{N}+#])";
        }

        /*
         * Không nhận nhầm C++ nằm bên trong C+++.
         */
        if ("C++".equalsIgnoreCase(keyword.trim())) {
            rightBoundary = "(?![\\p{L}\\p{N}+#])";
        }

        String regex = "(?iu)(?<![\\p{L}\\p{N}])"
                + Pattern.quote(keyword)
                + rightBoundary;

        return Pattern.compile(regex)
                .matcher(cvText)
                .find();
    }

    public record Result(
            int totalKeywords,
            List<String> matchedKeywords,
            List<String> missingKeywords,
            List<String> unclearKeywords,
            Double coveragePercent,
            boolean hasJdKeywords) {
    }
}
