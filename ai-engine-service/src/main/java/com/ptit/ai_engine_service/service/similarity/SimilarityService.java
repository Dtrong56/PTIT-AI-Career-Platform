
package com.ptit.ai_engine_service.service.similarity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class SimilarityService {

    private static final Logger log = LoggerFactory.getLogger(SimilarityService.class);

    private static final double MIN_COSINE = 0.40;
    private static final double MAX_COSINE = 0.85;

    private final EmbeddingModel embeddingModel;
    private final ObjectMapper objectMapper;

    public SimilarityService(
            EmbeddingModel embeddingModel,
            ObjectMapper objectMapper) {
        this.embeddingModel = embeddingModel;
        this.objectMapper = objectMapper;
    }

    public SimilarityResult calculateSimilarity(
            String structuredCv,
            String structuredJd) {

        long startTime = System.currentTimeMillis();

        log.info("[SIMILARITY] Building CV representative text");

        String cvText = buildCvRepresentativeText(structuredCv);

        log.info(
                "[SIMILARITY] CV representative text built: length={}",
                cvText.length());

        log.info("[SIMILARITY] Building JD representative text");

        String jdText = buildJdRepresentativeText(structuredJd);

        log.info(
                "[SIMILARITY] JD representative text built: length={}",
                jdText.length());

        if (cvText.isBlank() || jdText.isBlank()) {
            throw new IllegalArgumentException(
                    "CV or JD representative text is empty.");
        }

        log.info("[SIMILARITY] Calling embedding API for CV");

        long cvEmbeddingStart = System.currentTimeMillis();

        float[] cvEmbedding = embeddingModel.embed(cvText);

        log.info(
                "[SIMILARITY] CV embedding completed: dimensions={}, durationMs={}",
                cvEmbedding.length,
                System.currentTimeMillis() - cvEmbeddingStart);

        log.info("[SIMILARITY] Calling embedding API for JD");

        long jdEmbeddingStart = System.currentTimeMillis();

        float[] jdEmbedding = embeddingModel.embed(jdText);

        log.info(
                "[SIMILARITY] JD embedding completed: dimensions={}, durationMs={}",
                jdEmbedding.length,
                System.currentTimeMillis() - jdEmbeddingStart);

        log.info("[SIMILARITY] Calculating cosine similarity");

        double cosine = cosineSimilarity(cvEmbedding, jdEmbedding);
        double normalized = normalizeSemanticScore(cosine);

        log.info(
                "[SIMILARITY] Similarity completed: cosine={}, semanticScore={}, totalDurationMs={}",
                cosine,
                normalized,
                System.currentTimeMillis() - startTime);

        return new SimilarityResult(cosine, normalized);
    }

    private String buildCvRepresentativeText(String structuredCv) {
        JsonNode root = parseJson(structuredCv);

        List<String> sections = new ArrayList<>();

        addField(sections, "Skills", root.get("skills"));

        addField(sections, "Experience", root.get("experience"));

        addField(sections, "Projects", root.get("projects"));

        addField(sections, "Certificates", root.get("certifications"));

        addField(sections, "Education Major", extractEducationMajors(root));

        return String.join("\n", sections);
    }

    private String buildJdRepresentativeText(String structuredJd) {
        JsonNode root = parseJson(structuredJd);

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(
                    "Structured JSON must be a JSON object.");
        }

        List<String> sections = new ArrayList<>();

        addField(sections, "Job Title", root.get("jobTitle"));
        addField(sections, "Required Skills", filterSkills(root, "REQUIRED"));
        addField(sections, "Preferred Skills", filterSkills(root, "PREFERRED"));
        addField(sections, "Responsibilities", root.get("responsibilities"));
        addField(sections, "Qualifications", root.get("qualifications"));

        return String.join("\n", sections);
    }

    private JsonNode parseJson(String json) {
        try {
            if (json == null || json.isBlank()) {
                throw new IllegalArgumentException("Structured JSON must not be empty");
            }

            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Cannot parse structured JSON",
                    e);
        }
    }

    private void addField(
            List<String> sections,
            String label,
            JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return;
        }

        StringBuilder content = new StringBuilder();
        appendText(node, content);

        if (!content.isEmpty()) {
            sections.add(label + ": " + content);
        }
    }

    private void appendText(JsonNode node, StringBuilder output) {
        if (node == null || node.isNull()) {
            return;
        }

        if (node.isTextual() || node.isNumber() || node.isBoolean()) {
            String value = node.asText().trim();

            if (!value.isEmpty()) {
                if (!output.isEmpty()) {
                    output.append("; ");
                }
                output.append(value);
            }
            return;
        }

        if (node.isArray()) {
            node.forEach(child -> appendText(child, output));
            return;
        }

        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> appendText(entry.getValue(), output));
        }
    }

    private JsonNode extractEducationMajors(JsonNode root) {
        JsonNode education = root.get("education");

        if (education == null || !education.isArray()) {
            return objectMapper.createArrayNode();
        }

        var result = objectMapper.createArrayNode();

        education.forEach(item -> {
            JsonNode major = item.get("major");

            if (major != null && !major.isNull()) {
                result.add(major);
            }
        });

        return result;
    }

    private JsonNode filterSkills(JsonNode root, String skillType) {
        JsonNode skills = root.get("skills");

        var result = objectMapper.createArrayNode();

        if (skills == null || !skills.isArray()) {
            return result;
        }

        skills.forEach(skill -> {
            String type = skill.path("type").asText("");

            if (skillType.equalsIgnoreCase(type)) {
                result.add(skill);
            }
        });

        return result;
    }

    public double cosineSimilarity(float[] vectorA, float[] vectorB) {
        if (vectorA == null || vectorB == null
                || vectorA.length == 0
                || vectorA.length != vectorB.length) {
            throw new IllegalArgumentException(
                    "Invalid embedding vectors");
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += (double) vectorA[i] * vectorB[i];
            normA += (double) vectorA[i] * vectorA[i];
            normB += (double) vectorB[i] * vectorB[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            throw new IllegalArgumentException(
                    "Embedding vector must not be zero");
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public double calculateCosineSimilarity(
            String skillA,
            String skillB) {

        if (skillA == null || skillA.isBlank()
                || skillB == null || skillB.isBlank()) {
            throw new IllegalArgumentException(
                    "Skill text must not be empty");
        }

        log.debug("[SIMILARITY] Embedding skill pair for semantic comparison");

        long startTime = System.currentTimeMillis();

        float[] vectorA = embeddingModel.embed(skillA);
        float[] vectorB = embeddingModel.embed(skillB);

        double cosine = cosineSimilarity(vectorA, vectorB);

        log.debug(
                "[SIMILARITY] Skill pair comparison completed: cosine={}, durationMs={}",
                cosine,
                System.currentTimeMillis() - startTime);

        return cosine;
    }

    public double normalizeSemanticScore(double cosine) {
        double normalized = (cosine - MIN_COSINE)
                / (MAX_COSINE - MIN_COSINE);

        return Math.max(0.0, Math.min(1.0, normalized));
    }

    public record SimilarityResult(
            double cosineSimilarity,
            double semanticScore) {
    }

    /**
     * Tạo embedding cho một skill.
     * Vector chỉ được sử dụng trong bộ nhớ của lần phân tích hiện tại.
     */
    public float[] embedSkill(String skill) {

        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill must not be blank");
        }

        return embeddingModel.embed(skill.trim());
    }

    /**
     * Tính cosine similarity từ hai embedding đã có.
     * Không gọi Embedding API trong method này.
     */
    public double calculateCosineSimilarity(
            float[] vectorA,
            float[] vectorB) {

        if (vectorA == null || vectorB == null
                || vectorA.length == 0
                || vectorB.length == 0) {
            throw new IllegalArgumentException("Embedding vectors must not be empty");
        }

        if (vectorA.length != vectorB.length) {
            throw new IllegalArgumentException("Embedding dimensions do not match");
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += vectorA[i] * vectorA[i];
            normB += vectorB[i] * vectorB[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            throw new IllegalArgumentException("Embedding vector has zero magnitude");
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
