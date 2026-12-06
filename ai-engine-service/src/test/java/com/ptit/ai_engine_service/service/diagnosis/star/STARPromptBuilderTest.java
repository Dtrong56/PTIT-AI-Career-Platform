package com.ptit.ai_engine_service.service.diagnosis.star;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class STARPromptBuilderTest {

    private ObjectMapper objectMapper;
    private STARPromptBuilder promptBuilder;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        promptBuilder = new STARPromptBuilder(objectMapper);
    }

    @Test
    void shouldIncludeResultEvaluationRules() {

        String prompt = promptBuilder.buildSystemPrompt();

        assertTrue(prompt.contains(
                "Accept both quantitative and qualitative"));

        assertTrue(prompt.contains(
                "Do not mark a result as partial solely"));

        assertTrue(prompt.contains(
                "Never invent achievements"));
    }

    @Test
    void shouldIncludeProjectContextInUserPrompt() throws Exception {

        var entry = objectMapper.readTree("""
                {
                    "name": "E-Commerce Core",
                    "role": "Backend Team Leader",
                    "description": [
                        "Developed REST APIs",
                        "Reduced response time by 45%"
                    ]
                }
                """);

        String prompt = promptBuilder.buildUserPrompt(
                "Projects",
                entry);

        assertTrue(prompt.contains("Projects"));

        assertTrue(prompt.contains("E-Commerce Core"));

        assertTrue(prompt.contains("Backend Team Leader"));

        assertTrue(prompt.contains(
                "Reduced response time by 45%"));
    }

    @Test
    void shouldIncludeExperienceContextInUserPrompt()
            throws Exception {

        var entry = objectMapper.readTree("""
                {
                    "company": "ABC Company",
                    "position": "Backend Intern",
                    "description": [
                        "Implemented an order management system"
                    ]
                }
                """);

        String prompt = promptBuilder.buildUserPrompt(
                "Experience",
                entry);

        assertTrue(prompt.contains("Experience"));

        assertTrue(prompt.contains("ABC Company"));

        assertTrue(prompt.contains("Backend Intern"));

        assertTrue(prompt.contains(
                "Implemented an order management system"));
    }

    @Test
    void shouldRejectEmptySectionName() {

        var entry = objectMapper.createObjectNode();

        assertThrows(
                IllegalArgumentException.class,
                () -> promptBuilder.buildUserPrompt(
                        "",
                        entry));
    }

    @Test
    void shouldRejectNullEntry() {

        assertThrows(
                IllegalArgumentException.class,
                () -> promptBuilder.buildUserPrompt(
                        "Projects",
                        null));
    }
}