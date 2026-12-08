
package com.ptit.ai_engine_service.service.skillgap;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class SkillHierarchy {

    private static final String HIERARCHY_FILE = "skill-dictionary/skill-hierarchy.json";

    private final ObjectMapper objectMapper;

    private Map<String, Set<String>> skillRelations = Collections.emptyMap();

    public SkillHierarchy(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Load skill relationships from JSON
     * once when AI Engine starts.
     */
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

                    String normalizedJD = normalize(jdSkill);

                    if (normalizedJD.isBlank()) {
                        return;
                    }

                    Set<String> normalizedRelatedSkills = relatedSkills.stream()
                            .map(this::normalize)
                            .filter(skill -> !skill.isBlank())
                            .collect(Collectors.toUnmodifiableSet());

                    normalizedRelations.put(
                            normalizedJD,
                            normalizedRelatedSkills);
                });

                this.skillRelations = Collections.unmodifiableMap(
                        normalizedRelations);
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
     * Direction:
     * JD skill -> related CV skills.
     */
    public boolean isPartialMatch(
            String jdSkill,
            String cvSkill) {

        if (jdSkill == null || cvSkill == null) {
            return false;
        }

        String normalizedJD = normalize(jdSkill);
        String normalizedCV = normalize(cvSkill);

        Set<String> relatedSkills = skillRelations.get(normalizedJD);

        return relatedSkills != null
                && relatedSkills.contains(normalizedCV);
    }

    /**
     * Normalize skill names for comparison.
     */
    private String normalize(String skill) {

        if (skill == null) {
            return "";
        }

        return skill.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    /**
     * Return the number of configured JD skill rules.
     */
    public int getRelationshipCount() {
        return skillRelations.size();
    }
}
