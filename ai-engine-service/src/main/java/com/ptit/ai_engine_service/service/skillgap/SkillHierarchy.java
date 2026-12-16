
package com.ptit.ai_engine_service.service.skillgap;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ptit.ai_engine_service.service.normalization.skill.SkillNormalizationService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class SkillHierarchy {

    private static final String HIERARCHY_FILE = "skill-dictionary/skill-hierarchy.json";

    private final ObjectMapper objectMapper;
    private final SkillNormalizationService normalizationService;

    private Map<String, Set<String>> skillRelations = Collections.emptyMap();

    public SkillHierarchy(
            ObjectMapper objectMapper,
            SkillNormalizationService normalizationService) {
        this.objectMapper = objectMapper;
        this.normalizationService = normalizationService;
    }

    @PostConstruct
    public void loadSkillHierarchy() {

        try {
            ClassPathResource resource = new ClassPathResource(HIERARCHY_FILE);

            if (!resource.exists()) {
                throw new IllegalStateException(
                        "Skill hierarchy file not found: "
                                + HIERARCHY_FILE);
            }

            try (InputStream inputStream = resource.getInputStream()) {

                Map<String, Set<String>> rawRelations = objectMapper.readValue(
                        inputStream,
                        new TypeReference<Map<String, Set<String>>>() {
                        });

                Map<String, Set<String>> normalizedRelations = new LinkedHashMap<>();

                rawRelations.forEach((jdSkill, relatedSkills) -> {

                    String normalizedJD = canonicalize(jdSkill);

                    if (normalizedJD.isBlank()) {
                        return;
                    }

                    Set<String> normalizedRelatedSkills = normalizedRelations.computeIfAbsent(
                            normalizedJD,
                            key -> new LinkedHashSet<>());

                    if (relatedSkills == null) {
                        return;
                    }

                    relatedSkills.stream()
                            .map(this::canonicalize)
                            .filter(skill -> !skill.isBlank())
                            .filter(skill -> !skill.equals(normalizedJD))
                            .forEach(normalizedRelatedSkills::add);
                });

                Map<String, Set<String>> immutableRelations = new LinkedHashMap<>();

                normalizedRelations.forEach((key, value) -> immutableRelations.put(
                        key,
                        Collections.unmodifiableSet(
                                new LinkedHashSet<>(value))));

                this.skillRelations = Collections.unmodifiableMap(immutableRelations);
            }

            log.info(
                    "[SKILL-HIERARCHY] Loaded {} skill relationships",
                    skillRelations.size());

        } catch (Exception e) {

            log.error(
                    "[SKILL-HIERARCHY] Failed to load hierarchy file",
                    e);

            throw new IllegalStateException(
                    "Cannot initialize SkillHierarchy",
                    e);
        }
    }

    /**
     * Check whether a CV skill is related
     * to a JD skill according to configured rules.
     *
     * Direction: JD skill -> related CV skills.
     */
    public boolean isPartialMatch(
            String jdSkill,
            String cvSkill) {

        if (jdSkill == null || cvSkill == null) {
            return false;
        }

        String normalizedJD = canonicalize(jdSkill);
        String normalizedCV = canonicalize(cvSkill);

        if (normalizedJD.isBlank() || normalizedCV.isBlank()) {
            return false;
        }

        Set<String> relatedSkills = skillRelations.get(normalizedJD);

        return relatedSkills != null
                && relatedSkills.contains(normalizedCV);
    }

    /**
     * Convert a skill name or alias into its canonical name.
     * Unknown skills are retained in normalized lowercase form.
     */
    private String canonicalize(String skill) {

        if (skill == null || skill.isBlank()) {
            return "";
        }

        SkillNormalizationService.NormalizedSkill normalized = normalizationService.normalize(skill, null);

        if (normalized == null || normalized.name() == null) {
            return "";
        }

        return normalized.name()
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    public int getRelationshipCount() {
        return skillRelations.size();
    }
}
