
package com.ptit.ai_engine_service.service.diagnosis.layout;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LayoutAnalyzerTest {

    private LayoutAnalyzer layoutAnalyzer;

    @BeforeEach
    void setUp() {
        layoutAnalyzer = new LayoutAnalyzer(new ObjectMapper());
    }

    @Test
    void shouldReturn100PercentWhenAllFiveSectionsArePresent() {
        String cvJson = """
                {
                    "summary": "Java Backend Developer",
                    "skills": [
                        {
                            "name": "Java",
                            "level": "Advanced"
                        }
                    ],
                    "experience": [
                        {
                            "company": "ABC Company",
                            "position": "Java Developer",
                            "description": ["Developed REST APIs"]
                        }
                    ],
                    "projects": [
                        {
                            "name": "Career Platform",
                            "role": "Backend Developer",
                            "description": ["Built backend services"]
                        }
                    ],
                    "education": [
                        {
                            "school": "PTIT",
                            "degree": "Bachelor",
                            "major": "Information Technology"
                        }
                    ]
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(5, result.totalSections());
        assertEquals(5, result.presentSections());
        assertEquals(100.0, result.scorePercent());
        assertTrue(result.missingSections().isEmpty());
    }

    @Test
    void shouldReturnZeroPercentWhenAllSectionsAreEmpty() {
        String cvJson = """
                {
                    "summary": null,
                    "skills": [],
                    "experience": [],
                    "projects": [],
                    "education": []
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(5, result.totalSections());
        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
        assertEquals(5, result.missingSections().size());
    }

    @Test
    void shouldReturn20PercentWhenOnlySummaryIsPresent() {
        String cvJson = """
                {
                    "summary": "Java Backend Developer",
                    "skills": [],
                    "experience": [],
                    "projects": [],
                    "education": []
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(1, result.presentSections());
        assertEquals(20.0, result.scorePercent());
        assertEquals(4, result.missingSections().size());
    }

    @Test
    void shouldNotCountEmptyObjectsAsPresentSections() {
        String cvJson = """
                {
                    "summary": "",
                    "skills": [{}],
                    "experience": [{}],
                    "projects": [{}],
                    "education": [{}]
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
    }

    @Test
    void shouldNotCountNullValuesAsSectionContent() {
        String cvJson = """
                {
                    "summary": null,
                    "skills": [
                        {
                            "name": null,
                            "level": null
                        }
                    ],
                    "experience": [
                        {
                            "company": null,
                            "position": null,
                            "description": null
                        }
                    ],
                    "projects": [
                        {
                            "name": null,
                            "role": null,
                            "description": null
                        }
                    ],
                    "education": [
                        {
                            "school": null,
                            "degree": null,
                            "major": null
                        }
                    ]
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
    }

    @Test
    void shouldCountSkillsWhenSkillNameIsPresent() {
        String cvJson = """
                {
                    "summary": null,
                    "skills": [
                        {
                            "name": "Java",
                            "level": null
                        }
                    ],
                    "experience": [],
                    "projects": [],
                    "education": []
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(1, result.presentSections());
        assertTrue(result.sections().stream()
                .filter(section -> section.sectionName().equals("Skills"))
                .findFirst()
                .orElseThrow()
                .present());
        assertEquals(20.0, result.scorePercent());
    }

    @Test
    void shouldNotCountSkillsWhenOnlyLevelIsPresent() {
        String cvJson = """
                {
                    "summary": null,
                    "skills": [
                        {
                            "name": null,
                            "level": "Advanced"
                        }
                    ],
                    "experience": [],
                    "projects": [],
                    "education": []
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertFalse(
                result.sections().stream()
                        .filter(section -> section.sectionName().equals("Skills"))
                        .findFirst()
                        .orElseThrow()
                        .present());

        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
        assertTrue(result.missingSections().contains("Skills"));
    }

    @Test
    void shouldNotCountProjectWhenOnlyUrlIsPresent() {
        String cvJson = """
                {
                    "summary": null,
                    "skills": [],
                    "experience": [],
                    "projects": [
                        {
                            "name": null,
                            "role": null,
                            "url": "https://github.com/example/project",
                            "description": null
                        }
                    ],
                    "education": []
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertFalse(
                result.sections().stream()
                        .filter(section -> section.sectionName().equals("Projects"))
                        .findFirst()
                        .orElseThrow()
                        .present());

        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
        assertTrue(result.missingSections().contains("Projects"));
    }

    /**
     * Không tính Projects nếu chỉ có thời gian thực hiện.
     */
    @Test
    void shouldNotCountProjectWhenOnlyDatesArePresent() {
        String cvJson = """
                {
                    "projects": [
                        {
                            "startDate": "01/2025",
                            "endDate": "05/2025"
                        }
                    ]
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(0, result.presentSections());
        assertEquals(0.0, result.scorePercent());
        assertTrue(result.missingSections().contains("Projects"));
    }

    /**
     * Vẫn tính Projects khi có mô tả nội dung thực tế,
     * dù chưa có tên dự án.
     */
    @Test
    void shouldCountProjectWhenDescriptionIsPresent() {
        String cvJson = """
                {
                    "projects": [
                        {
                            "name": null,
                            "description": [
                                "Developed REST APIs using Spring Boot"
                            ]
                        }
                    ]
                }
                """;

        var result = layoutAnalyzer.analyze(cvJson);

        assertEquals(1, result.presentSections());
        assertEquals(20.0, result.scorePercent());
        assertFalse(result.missingSections().contains("Projects"));
    }

    @Test
    void shouldRejectInvalidJson() {
        String invalidJson = """
                {
                    "summary": "Developer",
                    "skills":
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> layoutAnalyzer.analyze(invalidJson));
    }

    @Test
    void shouldRejectJsonArrayAsRoot() {
        String invalidRoot = """
                [
                    {
                        "summary": "Developer"
                    }
                ]
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> layoutAnalyzer.analyze(invalidRoot));
    }
}
