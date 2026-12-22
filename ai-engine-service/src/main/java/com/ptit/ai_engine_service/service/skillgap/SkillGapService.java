package com.ptit.ai_engine_service.service.skillgap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ptit.ai_engine_service.dto.enums.MatchStatus;
import com.ptit.ai_engine_service.dto.enums.RequirementOperator;
import com.ptit.ai_engine_service.dto.enums.SkillType;
import com.ptit.ai_engine_service.dto.response.SkillGapResult;
import com.ptit.ai_engine_service.service.normalization.skill.SkillNormalizationService;
import com.ptit.ai_engine_service.service.similarity.SimilarityService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class SkillGapService {

    private static final Logger log = LoggerFactory.getLogger(SkillGapService.class);

    private static final double SEMANTIC_MATCH_THRESHOLD = 0.75;
    // private static final double SEMANTIC_STRONG_MATCH_THRESHOLD = 0.85;

    private static final double REQUIRED_WEIGHT = 1.0;
    private static final double PREFERRED_WEIGHT = 0.5;

    private final ObjectMapper objectMapper;
    private final SimilarityService similarityService;
    private final SkillNormalizationService skillNormalizationService;
    private final SkillHierarchy skillHierarchy;
    private final SemanticEvidenceEvaluator semanticEvidenceEvaluator;

    // Constructor
    public SkillGapService(
            ObjectMapper objectMapper,
            SimilarityService similarityService,
            SkillNormalizationService skillNormalizationService,
            SkillHierarchy skillHierarchy,
            SemanticEvidenceEvaluator semanticEvidenceEvaluator) {
        this.objectMapper = objectMapper;
        this.similarityService = similarityService;
        this.skillNormalizationService = skillNormalizationService;
        this.skillHierarchy = skillHierarchy;
        this.semanticEvidenceEvaluator = semanticEvidenceEvaluator;
    }

    /**
     * Analyze the skill gap between a structured CV and a structured JD.
     *
     * @param structuredCv The structured CV in JSON format.
     * @param structuredJd The structured JD in JSON format.
     * @return A Result object containing the skill gap analysis results and the
     *         overall skill score.
     * @throws Exception If there is an error during the analysis process.
     */

    public Result analyze(
            String structuredCv,
            String structuredJd) throws Exception {

        long startTime = System.currentTimeMillis();

        log.info("[SKILL-GAP] Starting skill gap analysis");

        JsonNode cv = objectMapper.readTree(structuredCv);
        JsonNode jd = objectMapper.readTree(structuredJd);

        JsonNode jdSkills = jd.path("skills");

        if (!jdSkills.isArray()) {
            return new Result(List.of(), 0.0);
        }

        log.info(
                "[SKILL-GAP] JD skills count: {}",
                jdSkills.size());

        Map<String, SkillCandidate> cvSkills = extractCVSkills(cv, jdSkills);

        // Prepare CV paragraphs for semantic evidence evaluation.
        List<SemanticEvidenceEvaluator.CvParagraph> cvParagraphs = extractCVParagraphs(cv);

        // Prepare JD skill requirements.
        List<SemanticEvidenceEvaluator.SkillRequirement> requirements = new ArrayList<>();

        for (JsonNode jdSkill : jdSkills) {

            String skillName = jdSkill.path("name").asText("").trim();

            if (skillName.isBlank()) {
                continue;
            }

            String skillKey = normalizeSkill(skillName);

            requirements.add(
                    new SemanticEvidenceEvaluator.SkillRequirement(
                            skillKey,
                            skillName));
        }

        // One Gemini call for all JD skills.
        Map<String, SemanticEvidenceEvaluator.SemanticEvidence> semanticEvidence = semanticEvidenceEvaluator.evaluate(
                requirements,
                cvParagraphs);

        log.info(
                "[SKILL-GAP] CV skill extraction completed: candidates={}",
                cvSkills.size());

        Map<String, float[]> skillEmbeddings = buildSkillEmbeddings(
                jdSkills,
                cvSkills);

        log.info(
                "[SKILL-GAP] Skill embedding preparation completed: uniqueEmbeddings={}",
                skillEmbeddings.size());

        List<SkillGapResult> results = new ArrayList<>();

        double totalWeightedScore = 0.0;
        double totalWeight = 0.0;

        // Lưu điểm của các nhóm OR.
        Map<OrGroupKey, OrGroupScore> orGroups = new LinkedHashMap<>();

        for (JsonNode jdSkill : jdSkills) {

            String skillName = jdSkill.path("name").asText("").trim();

            if (skillName.isBlank()) {
                continue;
            }

            SkillType type = parseSkillType(
                    jdSkill.path("type").asText("REQUIRED"));

            double weight = type == SkillType.REQUIRED
                    ? REQUIRED_WEIGHT
                    : PREFERRED_WEIGHT;

            String requirementGroup = jdSkill
                    .path("requirementGroup")
                    .asText(null);

            String operatorValue = jdSkill
                    .path("requirementOperator")
                    .asText(null);

            RequirementOperator requirementOperator = null;

            if (operatorValue != null && !operatorValue.isBlank()) {
                requirementOperator = RequirementOperator.valueOf(
                        operatorValue.trim().toUpperCase(Locale.ROOT));
            }

            SkillGapResult gap = matchSkill(
                    skillName,
                    type,
                    cvSkills,
                    skillEmbeddings,
                    semanticEvidence,
                    requirementGroup,
                    requirementOperator);

            log.info(
                    "[SKILL-GAP] Skill evaluated: type={}, status={}, score={}",
                    type,
                    gap.matchStatus(),
                    gap.score());

            results.add(gap);

            boolean isOrGroup = requirementGroup != null
                    && !requirementGroup.isBlank()
                    && requirementOperator == RequirementOperator.OR;

            if (isOrGroup) {

                OrGroupKey key = new OrGroupKey(
                        requirementGroup,
                        type);

                OrGroupScore groupScore = orGroups.computeIfAbsent(
                        key,
                        ignored -> new OrGroupScore(weight));

                groupScore.add(gap.score());

            } else {

                // Skill độc lập hoặc AND vẫn được tính riêng.
                totalWeightedScore += gap.score() * weight;
                totalWeight += weight;
            }
        }

        // Mỗi nhóm OR chỉ đóng góp một lần vào tổng điểm.
        for (Map.Entry<OrGroupKey, OrGroupScore> entry : orGroups.entrySet()) {

            OrGroupKey key = entry.getKey();
            OrGroupScore groupScore = entry.getValue();

            totalWeightedScore += groupScore.maxScore() * groupScore.weight();
            totalWeight += groupScore.weight();

            log.info(
                    "[SKILL-GAP] OR group evaluated: group={}, type={}, bestScore={}, weight={}",
                    key.group(),
                    key.type(),
                    groupScore.maxScore(),
                    groupScore.weight());
        }

        double skillScore = totalWeight == 0.0
                ? 0.0
                : totalWeightedScore / totalWeight;

        log.info(
                "[SKILL-GAP] Skill gap analysis completed: totalSkills={}, orGroups={}, skillScore={}, durationMs={}",
                results.size(),
                orGroups.size(),
                skillScore,
                System.currentTimeMillis() - startTime);

        return new Result(results, skillScore);
    }

    /**
     * Match a single JD skill against the CV skills.
     *
     * @param jdSkill  The JD skill to match.
     * @param type     The type of the JD skill (REQUIRED or PREFERRED).
     * @param cvSkills The map of CV skills to match against.
     * @return A SkillGapResult representing the match result for the JD skill.
     */
    private SkillGapResult matchSkill(
            String jdSkill,
            SkillType type,
            Map<String, SkillCandidate> cvSkills,
            Map<String, float[]> skillEmbeddings,
            Map<String, SemanticEvidenceEvaluator.SemanticEvidence> semanticEvidence,
            String requirementGroup,
            RequirementOperator requirementOperator) {

        String normalizedJD = normalizeSkill(jdSkill);

        // 1. Exact matching
        SkillCandidate exactMatch = cvSkills.get(normalizedJD);

        if (exactMatch != null) {

            if (exactMatch.hasEvidence()) {
                return matched(
                        jdSkill,
                        type,
                        1.0,
                        exactMatch.evidenceSummary(),
                        requirementGroup,
                        requirementOperator);
            }

            // CV lists the exact skill, but has no direct evidence.
            // Allow Gemini to verify practical evidence before UNCLEAR.
            SemanticEvidenceEvaluator.SemanticEvidence evaluatedEvidence = semanticEvidence.get(normalizedJD);

            if (evaluatedEvidence != null) {
                return matched(
                        jdSkill,
                        type,
                        1.0,
                        "Semantic evidence verified by AI. "
                                + "Source: " + evaluatedEvidence.source()
                                + ". Evidence: " + evaluatedEvidence.evidence()
                                + ". Reason: " + evaluatedEvidence.reason(),
                        requirementGroup,
                        requirementOperator);
            }

            return unclear(
                    jdSkill,
                    type,
                    requirementGroup,
                    requirementOperator);
        }

        log.debug("[SKILL-GAP] No exact match. Checking hierarchy...");

        // 2. Hierarchical matching
        SkillCandidate bestRelatedCandidate = null;

        for (SkillCandidate candidate : cvSkills.values()) {

            if (!skillHierarchy.isPartialMatch(
                    normalizedJD,
                    candidate.normalizedName())) {
                continue;
            }

            // Ưu tiên candidate có evidence.
            if (candidate.hasEvidence()) {
                bestRelatedCandidate = candidate;
                break;
            }

            // Chỉ lưu candidate chưa có evidence làm phương án dự phòng.
            if (bestRelatedCandidate == null) {
                bestRelatedCandidate = candidate;
            }
        }

        // Chỉ kết luận PARTIAL khi candidate có evidence.
        // Nếu chỉ có candidate thiếu evidence, tiếp tục Semantic matching.
        if (bestRelatedCandidate != null
                && bestRelatedCandidate.hasEvidence()) {

            return new SkillGapResult(
                    jdSkill,
                    type,
                    MatchStatus.PARTIAL,
                    0.5,
                    "CV demonstrates related skill: "
                            + bestRelatedCandidate.name()
                            + ". Evidence: "
                            + bestRelatedCandidate.evidenceSummary(),
                    requirementGroup,
                    requirementOperator);
        }

        log.debug("[SKILL-GAP] No hierarchical match with evidence. Checking semantic similarity...");

        // 3. Semantic Evidence Evaluation (Gemini)
        SemanticEvidenceEvaluator.SemanticEvidence evaluatedEvidence = semanticEvidence.get(normalizedJD);

        if (evaluatedEvidence != null) {

            log.info(
                    "[SKILL-GAP] Semantic evidence accepted: skill={}, source={}",
                    jdSkill,
                    evaluatedEvidence.source());

            return matched(
                    jdSkill,
                    type,
                    1.0,
                    "Semantic evidence verified by AI. "
                            + "Source: " + evaluatedEvidence.source()
                            + ". Evidence: " + evaluatedEvidence.evidence()
                            + ". Reason: " + evaluatedEvidence.reason(),
                    requirementGroup,
                    requirementOperator);
        }

        // 3. Semantic matching
        SkillCandidate bestCandidateWithEvidence = null;
        double bestSimilarityWithEvidence = -1.0;

        SkillCandidate bestCandidateWithoutEvidence = null;
        double bestSimilarityWithoutEvidence = -1.0;

        float[] jdVector = skillEmbeddings.get(normalizedJD);

        if (jdVector == null) {
            throw new IllegalStateException(
                    "JD skill embedding not found: " + jdSkill);
        }

        log.debug(
                "[SKILL-GAP] Starting semantic matching: jdSkill={}",
                jdSkill);

        for (SkillCandidate candidate : cvSkills.values()) {

            float[] cvVector = skillEmbeddings.get(
                    candidate.normalizedName());

            if (cvVector == null) {
                throw new IllegalStateException(
                        "CV skill embedding not found: " + candidate.name());
            }

            double similarity = similarityService.calculateCosineSimilarity(
                    jdVector,
                    cvVector);

            log.debug(
                    "[SKILL-GAP] Skill cosine comparison: jdSkill={}, cvSkill={}, similarity={}, evidence={}",
                    jdSkill,
                    candidate.name(),
                    round(similarity),
                    candidate.hasEvidence());

            if (similarity < SEMANTIC_MATCH_THRESHOLD) {
                continue;
            }

            if (candidate.hasEvidence()) {

                if (similarity > bestSimilarityWithEvidence) {
                    bestSimilarityWithEvidence = similarity;
                    bestCandidateWithEvidence = candidate;
                }

            } else {

                if (similarity > bestSimilarityWithoutEvidence) {
                    bestSimilarityWithoutEvidence = similarity;
                    bestCandidateWithoutEvidence = candidate;
                }
            }
        }

        // Ưu tiên candidate đạt ngưỡng và có evidence.
        if (bestCandidateWithEvidence != null) {

            return matched(
                    jdSkill,
                    type,
                    1.0,
                    "Semantically matched with "
                            + bestCandidateWithEvidence.name()
                            + ". Similarity: "
                            + round(bestSimilarityWithEvidence)
                            + ". Evidence: "
                            + bestCandidateWithEvidence.evidenceSummary(),
                    requirementGroup,
                    requirementOperator);
        }

        // Có candidate đạt ngưỡng nhưng không có evidence.
        if (bestCandidateWithoutEvidence != null) {

            return unclear(
                    jdSkill,
                    type,
                    requirementGroup,
                    requirementOperator);
        }

        // 4. No matching candidate
        return new SkillGapResult(
                jdSkill,
                type,
                MatchStatus.MISSING,
                0.0,
                null,
                requirementGroup,
                requirementOperator);
    }

    /**
     * Extract skills from the CV, including explicit skills, experience
     * technologies,
     * project technologies, and evidence from descriptions.
     *
     * @param cv       The structured CV in JSON format.
     * @param jdSkills The structured JD skills in JSON format.
     * @return A map of skill names to SkillCandidate objects representing the
     *         extracted skills.
     */
    private Map<String, SkillCandidate> extractCVSkills(
            JsonNode cv,
            JsonNode jdSkills) {

        Map<String, SkillCandidate> skills = new LinkedHashMap<>();

        // 1. Explicit skills: chỉ ghi nhận CV có liệt kê.
        JsonNode skillNodes = cv.path("skills");

        if (skillNodes.isArray()) {
            for (JsonNode skill : skillNodes) {

                String name = skill.path("name").asText("").trim();

                if (!name.isBlank()) {
                    addSkill(
                            skills,
                            name,
                            false,
                            "CV skills");
                }
            }
        }

        // 2. Experience technologies là evidence.
        extractTechnologies(
                skills,
                cv.path("experience"),
                "technologies",
                "Work experience");

        // 3. Project technologies là evidence.
        extractTechnologies(
                skills,
                cv.path("projects"),
                "technologies",
                "Projects");

        // 4. Evidence từ mô tả Experience.
        extractDescriptionEvidence(
                skills,
                cv.path("experience"),
                "Work experience");

        // 5. Evidence từ mô tả Projects.
        extractDescriptionEvidence(
                skills,
                cv.path("projects"),
                "Projects");

        // 6. Evidence từ Summary.
        JsonNode summary = cv.path("summary");

        markJDTextEvidence(
                skills,
                jdSkills,
                summary,
                "CV summary");

        // 7. Evidence từ Education.
        JsonNode education = cv.path("education");

        markJDTextEvidence(
                skills,
                jdSkills,
                education,
                "Education");

        // 8. Evidence từ mô tả Experience và Projects
        // nếu JD skill xuất hiện trực tiếp trong nội dung.
        if (jdSkills != null && jdSkills.isArray()) {

            for (JsonNode jdSkill : jdSkills) {

                String name = jdSkill.path("name").asText("").trim();

                if (name.isBlank()) {
                    continue;
                }

                markJDDescriptionEvidence(
                        skills,
                        name,
                        cv.path("experience"),
                        "Work experience");

                markJDDescriptionEvidence(
                        skills,
                        name,
                        cv.path("projects"),
                        "Projects");
            }
        }

        // 9. Evidence từ Languages.
        // Chỉ xác nhận khi tên ngôn ngữ trùng trực tiếp với JD skill.
        // Ví dụ: English -> English, không tự suy ra English Reading.
        extractLanguageEvidence(
                skills,
                cv.path("languages"),
                jdSkills);

        return skills;
    }

    /**
     * Extract technologies from a given field in the CV items and add them to the
     * skills map.
     *
     * @param skills The map of skill names to SkillCandidate objects.
     * @param items  The JSON array of CV items (experience or projects).
     * @param field  The field name containing the technologies.
     * @param source The source description for evidence.
     */
    private void extractTechnologies(
            Map<String, SkillCandidate> skills,
            JsonNode items,
            String field,
            String source) {

        if (!items.isArray()) {
            return;
        }

        for (JsonNode item : items) {

            JsonNode technologies = item.path(field);

            if (!technologies.isArray()) {
                continue;
            }

            for (JsonNode technology : technologies) {

                if (technology.isTextual()) {

                    String name = technology.asText().trim();

                    if (!name.isBlank()) {
                        addSkill(
                                skills,
                                name,
                                true,
                                source);
                    }
                }
            }
        }
    }

    /**
     * Extract skills from the descriptions of CV items and add them to the skills
     * map.
     *
     * @param skills The map of skill names to SkillCandidate objects.
     * @param items  The JSON array of CV items (experience or projects).
     * @param source The source description for evidence.
     */
    private void extractDescriptionEvidence(
            Map<String, SkillCandidate> skills,
            JsonNode items,
            String source) {

        if (!items.isArray()) {
            return;
        }

        for (JsonNode item : items) {

            JsonNode description = item.path("description");

            if (description.isArray()) {
                for (JsonNode sentence : description) {
                    if (sentence.isTextual()) {
                        markDescriptionEvidence(
                                skills,
                                sentence.asText(),
                                source);
                    }
                }
            } else if (description.isTextual()) {
                markDescriptionEvidence(
                        skills,
                        description.asText(),
                        source);
            }
        }
    }

    /**
     * HELPER METHODS
     */
    private void markDescriptionEvidence(
            Map<String, SkillCandidate> skills,
            String description,
            String source) {

        if (description == null || description.isBlank()) {
            return;
        }

        for (SkillCandidate candidate : skills.values()) {

            if (containsSkillPhrase(
                    description,
                    candidate.name())) {
                candidate.addEvidence(source + ": " + description.trim());
            }
        }
    }

    private boolean containsSkillPhrase(
            String text,
            String skill) {

        if (text == null || skill == null
                || text.isBlank() || skill.isBlank()) {
            return false;
        }

        // Danh sách các cách viết được chấp nhận
        // cho cùng một kỹ năng.
        List<String> skillNames = new ArrayList<>();

        // Thêm tên ban đầu.
        skillNames.add(skill);

        // Tìm tên chuẩn và các tên thay thế trong từ điển.
        skillNormalizationService.findKnown(skill)
                .ifPresent(known -> {
                    skillNames.add(known.name());
                    skillNames.addAll(
                            skillNormalizationService.findAliases(skill));
                });

        // Kiểm tra từng cách viết trong nội dung CV.
        for (String skillName : skillNames) {

            if (containsPhrase(text, skillName)) {
                return true;
            }
        }

        return false;
    }

    private boolean containsPhrase(
            String text,
            String phrase) {

        String regex = "(?<![\\p{L}\\p{N}])"
                + java.util.regex.Pattern.quote(phrase)
                + "(?![\\p{L}\\p{N}])";

        return java.util.regex.Pattern
                .compile(regex, java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(text)
                .find();
    }

    private void addSkill(
            Map<String, SkillCandidate> skills,
            String name,
            boolean hasEvidence,
            String source) {

        String normalized = normalizeSkill(name);

        SkillCandidate candidate = skills.computeIfAbsent(
                normalized,
                key -> new SkillCandidate(name, normalized));

        if (hasEvidence) {
            candidate.addEvidence(source);
        }
    }

    private String normalizeSkill(String name) {

        return skillNormalizationService
                .normalize(name, null)
                .name()
                .toLowerCase(Locale.ROOT);
    }

    private SkillType parseSkillType(String value) {

        try {
            return SkillType.valueOf(
                    value.trim().toUpperCase(Locale.ROOT));
        } catch (Exception exception) {
            return SkillType.REQUIRED;
        }
    }

    private SkillGapResult matched(
            String skillName,
            SkillType type,
            double score,
            String evidence,
            String requirementGroup,
            RequirementOperator requirementOperator) {

        return new SkillGapResult(
                skillName,
                type,
                MatchStatus.MATCHED,
                score,
                evidence,
                requirementGroup,
                requirementOperator);
    }

    private SkillGapResult unclear(
            String skillName,
            SkillType type,
            String requirementGroup,
            RequirementOperator requirementOperator) {

        return new SkillGapResult(
                skillName,
                type,
                MatchStatus.UNCLEAR,
                0.0,
                "CV lists this skill, but no supporting evidence "
                        + "was found in the available CV sections.",
                requirementGroup,
                requirementOperator);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static class SkillCandidate {

        private final String name;
        private final String normalizedName;
        private final List<String> evidence = new ArrayList<>();

        private SkillCandidate(
                String name,
                String normalizedName) {
            this.name = name;
            this.normalizedName = normalizedName;
        }

        private void addEvidence(String source) {
            if (!evidence.contains(source)) {
                evidence.add(source);
            }
        }

        private boolean hasEvidence() {
            return !evidence.isEmpty();
        }

        private String name() {
            return name;
        }

        private String normalizedName() {
            return normalizedName;
        }

        private String evidenceSummary() {
            return String.join("; ", evidence);
        }
    }

    /**
     * Mark evidence for JD skills found in the descriptions of CV items.
     *
     * @param skills  The map of skill names to SkillCandidate objects.
     * @param jdSkill The JD skill to check for evidence.
     * @param items   The JSON array of CV items (experience or projects).
     * @param source  The source description for evidence.
     */
    private void markJDDescriptionEvidence(
            Map<String, SkillCandidate> skills,
            String jdSkill,
            JsonNode items,
            String source) {

        if (items == null || !items.isArray()) {
            return;
        }

        for (JsonNode item : items) {

            JsonNode description = item.path("description");

            if (description.isArray()) {

                for (JsonNode sentence : description) {

                    if (!sentence.isTextual()) {
                        continue;
                    }

                    String content = sentence.asText().trim();

                    if (content.isBlank()) {
                        continue;
                    }

                    if (containsSkillPhrase(content, jdSkill)) {

                        addSkill(
                                skills,
                                jdSkill,
                                true,
                                source + ": " + content);
                    }
                }

            } else if (description.isTextual()) {

                String content = description.asText().trim();

                if (!content.isBlank()
                        && containsSkillPhrase(content, jdSkill)) {

                    addSkill(
                            skills,
                            jdSkill,
                            true,
                            source + ": " + content);
                }
            }
        }
    }

    /**
     * Tạo embedding cho tất cả JD skills và CV candidates.
     *
     * Cache chỉ tồn tại trong một lần analyze(), không dùng cache toàn cục.
     * Key là tên skill sau chuẩn hóa để tránh embedding trùng lặp.
     */
    private Map<String, float[]> buildSkillEmbeddings(
            JsonNode jdSkills,
            Map<String, SkillCandidate> cvSkills) {

        Map<String, float[]> embeddings = new LinkedHashMap<>();

        // 1. Embedding các CV candidates.
        for (SkillCandidate candidate : cvSkills.values()) {

            String key = candidate.normalizedName();

            if (embeddings.containsKey(key)) {
                continue;
            }

            try {
                long startTime = System.currentTimeMillis();

                float[] vector = similarityService.embedSkill(candidate.normalizedName());

                embeddings.put(key, vector);

                log.debug(
                        "[SKILL-GAP] CV skill embedded: original={}, normalized={}, dimensions={}, durationMs={}",
                        candidate.name(),
                        key,
                        vector.length,
                        System.currentTimeMillis() - startTime);

            } catch (Exception exception) {

                log.error(
                        "[SKILL-GAP] Cannot embed CV skill: {}",
                        candidate.name(),
                        exception);

                throw new IllegalStateException(
                        "Cannot embed CV skill: " + candidate.name(),
                        exception);
            }
        }

        // 2. Embedding các JD skills.
        for (JsonNode jdSkill : jdSkills) {

            String skillName = jdSkill.path("name").asText("").trim();

            if (skillName.isBlank()) {
                continue;
            }

            String key = normalizeSkill(skillName);

            if (embeddings.containsKey(key)) {
                continue;
            }

            try {
                long startTime = System.currentTimeMillis();

                float[] vector = similarityService.embedSkill(key);

                embeddings.put(key, vector);

                log.debug(
                        "[SKILL-GAP] JD skill embedded: original={}, normalized={}, dimensions={}, durationMs={}",
                        skillName,
                        key,
                        vector.length,
                        System.currentTimeMillis() - startTime);

            } catch (Exception exception) {

                log.error(
                        "[SKILL-GAP] Cannot embed JD skill: {}",
                        skillName,
                        exception);

                throw new IllegalStateException(
                        "Cannot embed JD skill: " + skillName,
                        exception);
            }
        }

        return embeddings;
    }

    private void markJDTextEvidence(
            Map<String, SkillCandidate> skills,
            JsonNode jdSkills,
            JsonNode content,
            String source) {

        if (jdSkills == null || !jdSkills.isArray()
                || content == null || content.isMissingNode()
                || content.isNull()) {
            return;
        }

        for (JsonNode jdSkill : jdSkills) {

            String skillName = jdSkill.path("name").asText("").trim();

            if (skillName.isBlank()) {
                continue;
            }

            if (containsSkillInNode(content, skillName)) {

                addSkill(
                        skills,
                        skillName,
                        true,
                        source);
            }
        }
    }

    private boolean containsSkillInNode(
            JsonNode node,
            String skillName) {

        if (node == null || node.isNull() || node.isMissingNode()) {
            return false;
        }

        if (node.isTextual()) {
            return containsSkillPhrase(
                    node.asText(),
                    skillName);
        }

        if (node.isContainerNode()) {

            for (JsonNode child : node) {

                if (containsSkillInNode(child, skillName)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Extract language skills from the CV and match them against the JD skills.
     * Only considers direct matches between language names and JD skill names.
     *
     * @param skills    The map of skill names to SkillCandidate objects.
     * @param languages The JSON array of languages in the CV.
     * @param jdSkills  The JSON array of skills in the JD.
     */
    private void extractLanguageEvidence(
            Map<String, SkillCandidate> skills,
            JsonNode languages,
            JsonNode jdSkills) {

        if (languages == null || !languages.isArray()
                || jdSkills == null || !jdSkills.isArray()) {
            return;
        }

        for (JsonNode language : languages) {

            String languageName = language.path("name").asText("").trim();
            String proficiency = language.path("proficiency").asText("").trim();

            if (languageName.isBlank()) {
                continue;
            }

            for (JsonNode jdSkill : jdSkills) {

                String jdSkillName = jdSkill.path("name").asText("").trim();

                if (jdSkillName.isBlank()) {
                    continue;
                }

                boolean isSameLanguage = normalizeLanguageName(languageName)
                        .equals(normalizeLanguageName(jdSkillName));

                if (!isSameLanguage) {
                    continue;
                }

                String evidence = languageName;

                if (!proficiency.isBlank()) {
                    evidence += " (" + proficiency + ")";
                }

                addSkill(
                        skills,
                        jdSkillName,
                        true,
                        "Languages: " + evidence);

                log.info(
                        "[SKILL-GAP] Language evidence found: cvLanguage={}, jdSkill={}, proficiency={}",
                        languageName,
                        jdSkillName,
                        proficiency);
            }
        }
    }

    /**
     * Normalize language names to a standard form for comparison.
     * For example, "English", "Tiếng Anh", and "Tieng Anh" are all normalized to
     * "english".
     *
     * @param name The language name to normalize.
     * @return The normalized language name.
     */
    private String normalizeLanguageName(String name) {

        if (name == null || name.isBlank()) {
            return "";
        }

        String normalized = name.trim().toLowerCase(Locale.ROOT);

        // Map các cách viết tiếng Anh về cùng một tên chuẩn.
        if (normalized.equals("english")
                || normalized.equals("tiếng anh")
                || normalized.equals("tieng anh")) {
            return "english";
        }

        return normalizeSkill(name);
    }

    /**
     * Extract CV paragraphs from the structured CV JSON.
     *
     * @param cv The structured CV in JSON format.
     * @return A list of CvParagraph objects representing the extracted paragraphs.
     */
    private List<SemanticEvidenceEvaluator.CvParagraph> extractCVParagraphs(
            JsonNode cv) {

        List<SemanticEvidenceEvaluator.CvParagraph> paragraphs = new ArrayList<>();

        // 1. Summary
        addParagraph(
                paragraphs,
                "CV Summary",
                cv.path("summary").asText(""));

        // 2. Work experience
        extractParagraphs(
                paragraphs,
                cv.path("experience"),
                "Work experience");

        // 3. Projects
        extractParagraphs(
                paragraphs,
                cv.path("projects"),
                "Projects");

        // 4. Education
        JsonNode education = cv.path("education");

        if (education.isArray()) {
            for (JsonNode item : education) {

                addParagraph(
                        paragraphs,
                        "Education",
                        item.path("major").asText(""));

                JsonNode details = item.path("details");

                if (details.isArray()) {
                    for (JsonNode detail : details) {
                        if (detail.isTextual()) {
                            addParagraph(
                                    paragraphs,
                                    "Education",
                                    detail.asText());
                        }
                    }
                } else if (details.isTextual()) {
                    addParagraph(
                            paragraphs,
                            "Education",
                            details.asText());
                }
            }
        }

        // 5. Certifications
        JsonNode certifications = cv.path("certifications");

        if (certifications.isArray()) {
            for (JsonNode certification : certifications) {

                addParagraph(
                        paragraphs,
                        "Certifications",
                        certification.path("name").asText(""));
            }
        }

        // 6. Languages
        JsonNode languages = cv.path("languages");

        if (languages.isArray()) {
            for (JsonNode language : languages) {

                addParagraph(
                        paragraphs,
                        "Languages",
                        language.path("name").asText(""));

                addParagraph(
                        paragraphs,
                        "Languages",
                        language.path("proficiency").asText(""));
            }
        }

        log.info(
                "[SKILL-GAP] CV paragraphs prepared for semantic evaluation: count={}",
                paragraphs.size());

        return paragraphs;
    }

    /**
     * Extract CV paragraphs from the structured CV JSON.
     *
     * @param cv The structured CV in JSON format.
     * @return A list of CvParagraph objects representing the extracted paragraphs.
     */
    private void extractParagraphs(
            List<SemanticEvidenceEvaluator.CvParagraph> paragraphs,
            JsonNode items,
            String source) {

        if (items == null || !items.isArray()) {
            return;
        }

        for (JsonNode item : items) {

            JsonNode description = item.path("description");

            if (description.isTextual()) {

                addParagraph(
                        paragraphs,
                        source,
                        description.asText());

            } else if (description.isArray()) {

                for (JsonNode sentence : description) {

                    if (sentence.isTextual()) {
                        addParagraph(
                                paragraphs,
                                source,
                                sentence.asText());
                    }
                }
            }
        }
    }

    /**
     * Add a CV paragraph to the list if it is not blank.
     *
     * @param paragraphs The list of CvParagraph objects to add to.
     * @param source     The source description for the paragraph.
     * @param content    The content of the paragraph.
     */
    private void addParagraph(
            List<SemanticEvidenceEvaluator.CvParagraph> paragraphs,
            String source,
            String content) {

        if (content == null || content.isBlank()) {
            return;
        }

        String cleaned = content.trim();

        paragraphs.add(
                new SemanticEvidenceEvaluator.CvParagraph(
                        source,
                        cleaned));
    }

    /**
     * Record class to represent a unique key for OR groups based on group name and
     * skill type.
     */
    private record OrGroupKey(
            String group,
            SkillType type) {
    }

    private static class OrGroupScore {

        private final double weight;
        private double maxScore;

        private OrGroupScore(double weight) {
            this.weight = weight;
            this.maxScore = 0.0;
        }

        private void add(double score) {
            this.maxScore = Math.max(this.maxScore, score);
        }

        private double maxScore() {
            return maxScore;
        }

        private double weight() {
            return weight;
        }
    }

    // record class to hold the result of skill gap analysis
    public record Result(
            List<SkillGapResult> skillGaps,
            double skillScore) {
    }
}
