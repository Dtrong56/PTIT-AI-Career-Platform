
package com.ptit.ai_engine_service.service.skillgap;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkillHierarchyTest {

        private SkillHierarchy skillHierarchy;

        @BeforeEach
        void setUp() {
                skillHierarchy = new SkillHierarchy(
                                new ObjectMapper(), null);

                skillHierarchy.loadSkillHierarchy();
        }

        @Test
        void shouldMatchSpringFrameworkWithSpringBoot() {

                assertTrue(
                                skillHierarchy.isPartialMatch(
                                                "spring boot",
                                                "spring framework"));
        }

        @Test
        void shouldMatchTypeScriptWithJavaScript() {

                assertTrue(
                                skillHierarchy.isPartialMatch(
                                                "typescript",
                                                "javascript"));
        }

        @Test
        void shouldMatchNextJsWithReact() {

                assertTrue(
                                skillHierarchy.isPartialMatch(
                                                "next.js",
                                                "react"));
        }

        @Test
        void shouldNotMatchUnrelatedSkills() {

                assertFalse(
                                skillHierarchy.isPartialMatch(
                                                "spring boot",
                                                "mysql"));
        }

        @Test
        void shouldIgnoreLetterCase() {

                assertTrue(
                                skillHierarchy.isPartialMatch(
                                                "Spring Boot",
                                                "Spring Framework"));
        }

        @Test
        void shouldIgnoreExtraSpaces() {

                assertTrue(
                                skillHierarchy.isPartialMatch(
                                                "  spring boot  ",
                                                " spring   framework "));
        }

        @Test
        void shouldReturnFalseForNullSkills() {

                assertFalse(
                                skillHierarchy.isPartialMatch(
                                                null,
                                                "spring framework"));

                assertFalse(
                                skillHierarchy.isPartialMatch(
                                                "spring boot",
                                                null));
        }
}
