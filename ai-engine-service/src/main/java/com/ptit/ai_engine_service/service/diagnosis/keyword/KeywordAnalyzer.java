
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

            // 3. Thu thập nội dung CV phục vụ đối chiếu keyword.
            List<String> searchableContent = new ArrayList<>();
            List<String> explicitSkillTerms = new ArrayList<>();

            // Summary: chỉ dùng để xác định keyword xuất hiện.
            appendTextValues(
                    cv.path("summary"),
                    searchableContent);

            // Skills: lấy tên kỹ năng, không lấy category hoặc level.
            appendSkillNames(
                    cv.path("skills"),
                    explicitSkillTerms);

            // Projects: lấy description và technologies.
            appendEvidenceValues(
                    cv.path("projects"),
                    searchableContent);

            appendTechnologyValues(
                    cv.path("projects"),
                    explicitSkillTerms);

            // Experience: lấy description và technologies.
            appendEvidenceValues(
                    cv.path("experience"),
                    searchableContent);

            appendTechnologyValues(
                    cv.path("experience"),
                    explicitSkillTerms);

            // Education: sử dụng chuyên ngành và nội dung học tập
            // để xác định keyword đã xuất hiện trong CV.
            appendEducationValues(
                    cv.path("education"),
                    searchableContent);

            // Certifications: sử dụng tên chứng chỉ để đối chiếu keyword.
            appendNamedValues(
                    cv.path("certifications"),
                    "name",
                    searchableContent);

            // Languages: sử dụng tên ngôn ngữ để đối chiếu keyword.
            appendNamedValues(
                    cv.path("languages"),
                    "name",
                    searchableContent);

            // Chỉ description mới được xem là ngữ cảnh minh chứng.
            List<String> evidenceContent = new ArrayList<>();

            appendEvidenceValues(
                    cv.path("projects"),
                    evidenceContent);

            appendEvidenceValues(
                    cv.path("experience"),
                    evidenceContent);
            // Chứng chỉ và ngôn ngữ là minh chứng trực tiếp
            // cho những yêu cầu tương ứng trong JD.
            appendNamedValues(
                    cv.path("certifications"),
                    "name",
                    evidenceContent);

            appendNamedValues(
                    cv.path("languages"),
                    "name",
                    evidenceContent);

            List<String> matchedKeywords = new ArrayList<>();
            List<String> missingKeywords = new ArrayList<>();
            List<String> unclearKeywords = new ArrayList<>();

            // 4. Đối chiếu từng keyword JD với CV.
            for (String keyword : keywords.values()) {

                // Kiểm tra keyword có xuất hiện trong CV hay không.
                boolean foundInCv = explicitSkillTerms.stream()
                        .anyMatch(text -> containsExplicitSkill(text, keyword))
                        || searchableContent.stream()
                                .anyMatch(text -> containsSkill(text, keyword));

                if (!foundInCv) {
                    missingKeywords.add(keyword);
                    continue;
                }

                // Kiểm tra keyword có minh chứng trong Projects
                // hoặc Experience hay không.
                boolean hasEvidence = evidenceContent.stream()
                        .anyMatch(text -> containsSkill(text, keyword));

                if (hasEvidence) {
                    matchedKeywords.add(keyword);
                } else {
                    unclearKeywords.add(keyword);
                }
            }

            // 5. Tính Keyword Coverage.
            // Coverage phản ánh tỷ lệ keyword đã xuất hiện trong CV,
            // bao gồm cả MATCHED và UNCLEAR.
            int totalKeywords = keywords.size();

            int foundKeywords = matchedKeywords.size()
                    + unclearKeywords.size();

            double coverage = (double) foundKeywords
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
     * trong phần mô tả Projects hoặc Experience.
     *
     * Không sử dụng tên công ty, tên dự án,
     * technologies hoặc thông tin phân loại làm minh chứng.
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

        }
    }

    /**
     * Thu thập thông tin chuyên ngành và nội dung học tập
     * trong Education để đối chiếu keyword.
     *
     * Không sử dụng tên trường, thời gian hoặc GPA.
     * Education không được xem là minh chứng thực hành
     * trong Projects hoặc Experience.
     */
    private void appendEducationValues(
            JsonNode education,
            List<String> target) {

        if (education == null || !education.isArray()) {
            return;
        }

        for (JsonNode entry : education) {

            if (!entry.isObject()) {
                continue;
            }

            // Chuyên ngành đào tạo.
            appendTextValues(
                    entry.path("major"),
                    target);

            // Nội dung học tập, môn học liên quan.
            appendTextValues(
                    entry.path("details"),
                    target);
        }
    }

    /**
     * Thu thập tên kỹ năng từ Structured CV.
     */
    private void appendSkillNames(
            JsonNode skills,
            List<String> target) {

        if (skills == null || !skills.isArray()) {
            return;
        }

        for (JsonNode skill : skills) {

            if (!skill.isObject()) {
                continue;
            }

            String name = skill.path("name")
                    .asText("")
                    .trim();

            if (!name.isBlank()) {
                target.add(name);
            }
        }
    }

    /**
     * Thu thập tên từ các section dạng danh sách object
     * như Certifications và Languages.
     *
     * Chỉ lấy trường name, không lấy issuer,
     * date hoặc proficiency làm keyword.
     */
    private void appendNamedValues(
            JsonNode entries,
            String fieldName,
            List<String> target) {

        if (entries == null || !entries.isArray()) {
            return;
        }

        for (JsonNode entry : entries) {

            if (!entry.isObject()) {
                continue;
            }

            appendTextValues(
                    entry.path(fieldName),
                    target);
        }
    }

    /**
     * Thu thập technologies từ Projects hoặc Experience.
     *
     * Technologies chỉ xác nhận keyword xuất hiện,
     * không được xem là minh chứng sử dụng thực tế.
     */
    private void appendTechnologyValues(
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
                    entry.path("technologies"),
                    target);
        }
    }

    private boolean containsExplicitSkill(
            String cvSkillName,
            String keyword) {

        if (cvSkillName == null || cvSkillName.isBlank()) {
            return false;
        }

        var entry = skillDictionary.find(keyword);

        if (entry != null
                && ("Go".equalsIgnoreCase(entry.name())
                        || "REST API".equalsIgnoreCase(entry.name())
                        || "Oracle Database".equalsIgnoreCase(entry.name())
                        || "React".equalsIgnoreCase(entry.name())
                        || "Express.js".equalsIgnoreCase(entry.name())
                        || "Swift".equalsIgnoreCase(entry.name())
                        || "Spring Framework".equalsIgnoreCase(entry.name())
                        || "Java".equalsIgnoreCase(entry.name()))) {

            return matchesExactSkillOrAlias(cvSkillName, entry);
        }

        return containsSkill(cvSkillName, keyword);
    }

    private boolean matchesExactSkillOrAlias(
            String candidate,
            SkillDictionary.SkillEntry entry) {

        String cleanedCandidate = candidate.trim();

        if (entry.name().equalsIgnoreCase(cleanedCandidate)) {
            return true;
        }

        if (entry.aliases() == null) {
            return false;
        }

        for (String alias : entry.aliases()) {

            if (alias != null
                    && alias.trim().equalsIgnoreCase(cleanedCandidate)) {
                return true;
            }
        }

        return false;
    }

    private boolean containsGoLanguageContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String goToken = "(?<![\\p{L}\\p{N}])(?-i:Go)(?![\\p{L}\\p{N}])";

        String beforeGo = "(?iu)(?:using|with|in|written\\s+in"
                + "|built\\s+with|built\\s+using"
                + "|developed\\s+in|developed\\s+with"
                + "|developed\\s+using"
                + "|implemented\\s+in|implemented\\s+with"
                + "|experience\\s+with|proficient\\s+in"
                + "|familiar\\s+with|knowledge\\s+of"
                + "|working\\s+with|worked\\s+with"
                + "|programming\\s+in)\\s+"
                + goToken;

        String afterGo = "(?iu)" + goToken
                + "(?:\\s+|-)"
                + "(?:programming\\s+language|language"
                + "|developer|development|backend"
                + "|microservices?|based)\\b";

        return Pattern.compile(beforeGo).matcher(text).find()
                || Pattern.compile(afterGo).matcher(text).find();
    }

    private boolean containsRestApiContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String regex = "(?iu)(?<![\\p{L}\\p{N}])"
                + "(?:REST\\s*[- ]?API(?:s)?"
                + "|RESTful(?:\\s+(?:API(?:s)?|Web\\s+Services))?"
                + "|REST\\s+(?:endpoints?|services?|architecture"
                + "|architectural\\s+style))"
                + "(?![\\p{L}\\p{N}])";

        return Pattern.compile(regex)
                .matcher(text)
                .find();
    }

    private boolean containsOracleDatabaseContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String regex = "(?iu)(?<![\\p{L}\\p{N}])"
                + "Oracle\\s+(?:Database|DB|RDBMS|SQL)"
                + "(?![\\p{L}\\p{N}])";

        return Pattern.compile(regex)
                .matcher(text)
                .find();
    }

    private boolean containsReactContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String reactAlias = "(?iu)(?<![\\p{L}\\p{N}])(?:ReactJS|React\\.js)"
                + "(?![\\p{L}\\p{N}])";

        String reactToken = "(?<![\\p{L}\\p{N}])(?-i:React)(?![\\p{L}\\p{N}])";

        String before = "(?iu)(?:using|with|via|in|used"
                + "|built\\s+with|developed\\s+with"
                + "|implemented\\s+with|experience\\s+with"
                + "|proficient\\s+in|familiar\\s+with"
                + "|worked\\s+with)\\s+" + reactToken;

        String after = "(?iu)" + reactToken
                + "\\s+(?:framework|library|components?"
                + "|hooks?|router|frontend|front-end"
                + "|application|app|UI)\\b";

        return Pattern.compile(reactAlias).matcher(text).find()
                || Pattern.compile(before).matcher(text).find()
                || Pattern.compile(after).matcher(text).find();
    }

    private boolean containsExpressContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String expressAlias = "(?iu)(?<![\\p{L}\\p{N}])"
                + "(?:Express\\.js|ExpressJS)"
                + "(?![\\p{L}\\p{N}])";

        String expressToken = "(?<![\\p{L}\\p{N}])(?-i:Express)(?![\\p{L}\\p{N}])";

        String before = "(?iu)(?:using|with|via|used"
                + "|built\\s+with|developed\\s+with"
                + "|implemented\\s+with|experience\\s+with"
                + "|proficient\\s+in|familiar\\s+with"
                + "|worked\\s+with)\\s+" + expressToken;

        String after = "(?iu)" + expressToken
                + "\\s+(?:framework|server|router|middleware"
                + "|application|app|API|routes?)\\b";

        return Pattern.compile(expressAlias).matcher(text).find()
                || Pattern.compile(before).matcher(text).find()
                || Pattern.compile(after).matcher(text).find();
    }

    private boolean containsSwiftContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String swiftToken = "(?<![\\p{L}\\p{N}])(?-i:Swift)(?![\\p{L}\\p{N}])";

        String before = "(?iu)(?:using|written\\s+in"
                + "|developed\\s+in|developed\\s+with"
                + "|built\\s+with|implemented\\s+in"
                + "|implemented\\s+with|programming\\s+in"
                + "|experience\\s+with|proficient\\s+in"
                + "|familiar\\s+with|worked\\s+with)\\s+"
                + swiftToken;

        String after = "(?iu)" + swiftToken
                + "\\s+(?:programming\\s+language|language"
                + "|developer|development|code"
                + "|application|app)\\b";

        return Pattern.compile(before).matcher(text).find()
                || Pattern.compile(after).matcher(text).find();
    }

    private boolean containsSpringFrameworkContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String fullName = "(?iu)(?<![\\p{L}\\p{N}])"
                + "Spring\\s+Framework"
                + "(?![\\p{L}\\p{N}])";

        String springModules = "(?iu)(?<![\\p{L}\\p{N}])Spring\\s+"
                + "(?:MVC|Security|Data|Web|AOP|Batch"
                + "|Integration|JDBC|ORM|Core|Context|Transaction)"
                + "(?![\\p{L}\\p{N}])";

        String springToken = "(?<![\\p{L}\\p{N}])(?-i:Spring)(?![\\p{L}\\p{N}])";

        String before = "(?iu)(?:using|with|via|used"
                + "|built\\s+with|developed\\s+with"
                + "|implemented\\s+with|experience\\s+with"
                + "|proficient\\s+in|familiar\\s+with"
                + "|worked\\s+with)\\s+"
                + springToken
                + "(?!\\s+(?:Boot|Cloud)\\b)";

        return Pattern.compile(fullName).matcher(text).find()
                || Pattern.compile(springModules).matcher(text).find()
                || Pattern.compile(before).matcher(text).find();
    }

    private boolean containsJavaContext(String text) {

        if (text == null || text.isBlank()) {
            return false;
        }

        String javaAlias = "(?iu)(?<![\\p{L}\\p{N}])"
                + "Java\\s+(?:SE|Standard\\s+Edition)"
                + "(?![\\p{L}\\p{N}])";

        String javaToken = "(?<![\\p{L}\\p{N}])(?-i:Java)(?![\\p{L}\\p{N}])";

        String before = "(?iu)(?:using|written\\s+in"
                + "|developed\\s+in|developed\\s+with"
                + "|built\\s+with|implemented\\s+in"
                + "|implemented\\s+with|programming\\s+in"
                + "|experience\\s+with|proficient\\s+in"
                + "|familiar\\s+with|worked\\s+with)\\s+"
                + javaToken;

        String after = "(?iu)" + javaToken
                + "(?:\\s+|-)(?:programming\\s+language"
                + "|programming|language|developer|development"
                + "|application|app|backend|based|code"
                + "|Spring\\s+(?:Boot|Framework))\\b";

        return Pattern.compile(javaAlias).matcher(text).find()
                || Pattern.compile(before).matcher(text).find()
                || Pattern.compile(after).matcher(text).find();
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

        if ("REST API".equalsIgnoreCase(skillEntry.name())) {
            return containsRestApiContext(cvText);
        }

        if ("Oracle Database".equalsIgnoreCase(skillEntry.name())) {
            return containsOracleDatabaseContext(cvText);
        }

        if ("React".equalsIgnoreCase(skillEntry.name())) {
            return containsReactContext(cvText);
        }

        if ("Express.js".equalsIgnoreCase(skillEntry.name())) {
            return containsExpressContext(cvText);
        }

        if ("Swift".equalsIgnoreCase(skillEntry.name())) {
            return containsSwiftContext(cvText);
        }

        if ("Spring Framework".equalsIgnoreCase(skillEntry.name())) {
            return containsSpringFrameworkContext(cvText);
        }

        if ("Java".equalsIgnoreCase(skillEntry.name())) {
            return containsJavaContext(cvText);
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

        /*
         * Go cũng là một động từ phổ biến trong tiếng Anh.
         * Vì vậy, chỉ nhận diện tên ngôn ngữ Go đúng cách viết
         * chuẩn, phân biệt chữ hoa và chữ thường.
         *
         * Alias Golang vẫn được xử lý bằng logic thông thường.
         */
        if ("Go".equalsIgnoreCase(keyword.trim())) {
            return containsGoLanguageContext(cvText);
        }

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
