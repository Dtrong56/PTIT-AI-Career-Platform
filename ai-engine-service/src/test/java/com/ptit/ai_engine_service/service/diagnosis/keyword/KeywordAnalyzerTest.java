
package com.ptit.ai_engine_service.service.diagnosis.keyword;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ptit.ai_engine_service.service.normalization.skill.SkillDictionary;
import com.ptit.ai_engine_service.service.normalization.skill.SkillNormalizationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeywordAnalyzerTest {

    private KeywordAnalyzer keywordAnalyzer;

    @BeforeEach
    void setUp() throws Exception {

        ObjectMapper objectMapper = new ObjectMapper();

        SkillDictionary skillDictionary = new SkillDictionary(objectMapper);

        SkillNormalizationService normalizationService = new SkillNormalizationService(skillDictionary);

        keywordAnalyzer = new KeywordAnalyzer(
                objectMapper,
                normalizationService,
                skillDictionary);
    }

    /**
     * JD yêu cầu JavaScript.
     * CV ghi JS.
     * Kết quả phải khớp.
     */
    @Test
    void shouldMatchJavaScriptAlias() {

        var result = analyze(
                "[\"JS\"]",
                """
                        [
                            {
                                "name": "JavaScript",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertEquals(1, result.totalKeywords());
        assertTrue(result.matchedKeywords().contains("JavaScript"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * JD yêu cầu React.
     * CV ghi React.js.
     */
    @Test
    void shouldMatchReactAlias() {

        var result = analyze(
                "[\"React.js\"]",
                """
                        [
                            {
                                "name": "React",
                                "category": "FRAMEWORK"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().contains("React"));
        assertTrue(result.missingKeywords().isEmpty());
    }

    /**
     * JD yêu cầu Spring Framework.
     * CV chỉ ghi Spring Boot.
     * Không được nhận nhầm.
     */
    @Test
    void shouldNotMatchSpringBootAsSpringFramework() {

        var result = analyze(
                "[\"Spring Boot\"]",
                """
                        [
                            {
                                "name": "Spring Framework",
                                "category": "FRAMEWORK"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.missingKeywords().contains("Spring Framework"));
    }

    /**
     * JD yêu cầu Spring Framework.
     * CV ghi Spring.
     * Phải nhận diện alias.
     */
    @Test
    void shouldMatchSpringFrameworkAlias() {

        var result = analyze(
                "[\"Spring\"]",
                """
                        [
                            {
                                "name": "Spring Framework",
                                "category": "FRAMEWORK"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().contains("Spring Framework"));
        assertTrue(result.missingKeywords().isEmpty());
    }

    /**
     * JD yêu cầu C.
     * CV ghi C++.
     * Không được nhận nhầm.
     */
    @Test
    void shouldNotMatchCAsCpp() {

        var result = analyze(
                "[\"C++\"]",
                """
                        [
                            {
                                "name": "C",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.missingKeywords().contains("C"));
    }

    /**
     * JD yêu cầu C.
     * CV ghi C#.
     * Không được nhận nhầm.
     */
    @Test
    void shouldNotMatchCAsCSharp() {

        var result = analyze(
                "[\"C#\"]",
                """
                        [
                            {
                                "name": "C",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.missingKeywords().contains("C"));
    }

    /**
     * JD yêu cầu C++.
     * CV ghi đúng C++.
     */
    @Test
    void shouldMatchCpp() {

        var result = analyze(
                "[\"C++\"]",
                """
                        [
                            {
                                "name": "C++",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().contains("C++"));
        assertTrue(result.missingKeywords().isEmpty());
    }

    @Test
    void shouldNotMatchCppWithExtraPlus() {

        var result = analyze(
                "[\"C+++\"]",
                """
                        [
                            {
                                "name": "C++",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.missingKeywords().contains("C++"));
    }

    /**
     * JD yêu cầu .NET.
     * CV ghi đúng .NET.
     */
    @Test
    void shouldMatchDotNet() {

        var result = analyze(
                "[\".NET\"]",
                """
                        [
                            {
                                "name": ".NET",
                                "category": "PLATFORM"
                            }
                        ]
                        """);

        assertTrue(result.matchedKeywords().contains(".NET"));
        assertTrue(result.missingKeywords().isEmpty());
    }

    /**
     * Kiểm tra Keyword Coverage.
     *
     * JD: JavaScript, React, Java.
     * CV: JS, React.js.
     *
     * Kết quả: 2/3 = 66.67%.
     */
    @Test
    void shouldCalculateKeywordCoverageCorrectly() {

        var result = analyze(
                "[\"JS\", \"React.js\"]",
                """
                        [
                            {
                                "name": "JavaScript",
                                "category": "PROGRAMMING_LANGUAGE"
                            },
                            {
                                "name": "React",
                                "category": "FRAMEWORK"
                            },
                            {
                                "name": "Java",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertEquals(3, result.totalKeywords());

        assertEquals(2, result.matchedKeywords().size());

        assertEquals(1, result.missingKeywords().size());

        assertTrue(result.missingKeywords().contains("Java"));

        assertEquals(66.67, result.coveragePercent());
    }

    /**
     * Không nhận diện metadata phân loại kỹ năng
     * thành một kỹ năng thực tế trong CV.
     */
    @Test
    void shouldNotMatchKeywordFromSkillCategory() {

        var result = analyze(
                """
                        [
                            {
                                "name": "MySQL",
                                "category": "DATABASE",
                                "level": null
                            }
                        ]
                        """,
                """
                        [
                            {
                                "name": "Database",
                                "category": "OTHER"
                            }
                        ]
                        """);

        assertEquals(1, result.totalKeywords());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(1, result.missingKeywords().size());
        assertEquals(0.0, result.coveragePercent());
    }

    /**
     * Không ghép hai giá trị độc lập
     * thành một từ khóa kỹ năng.
     */
    @Test
    void shouldNotMatchKeywordAcrossSeparateValues() {

        var result = analyze(
                "[\"Spring\", \"Boot\"]",
                """
                        [
                            {
                                "name": "Spring Boot",
                                "category": "FRAMEWORK"
                            }
                        ]
                        """);

        assertEquals(1, result.totalKeywords());
        assertTrue(result.matchedKeywords().isEmpty());

        assertTrue(
                result.missingKeywords().contains("Spring Boot"));

        assertEquals(0.0, result.coveragePercent());
    }

    /**
     * Keyword có trong Skills nhưng chưa có
     * ngữ cảnh sử dụng trong Projects hoặc Experience.
     */
    @Test
    void shouldMarkKeywordAsUnclearWhenOnlyListedInSkills() {

        var result = analyze(
                "[\"Java\"]",
                """
                        [
                            {
                                "name": "Java",
                                "category": "PROGRAMMING_LANGUAGE"
                            }
                        ]
                        """);

        assertEquals(1, result.totalKeywords());

        assertTrue(result.matchedKeywords().contains("Java"));

        assertTrue(result.unclearKeywords().contains("Java"));

        assertTrue(result.missingKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Keyword có ngữ cảnh trong mô tả dự án
     * thì không thuộc danh sách unclear.
     */
    @Test
    void shouldNotMarkKeywordAsUnclearWhenProjectEvidenceExists() {

        String cvJson = """
                {
                    "skills": [
                        {"name": "Java"}
                    ],
                    "projects": [
                        {
                            "name": "Career Platform",
                            "description": [
                                "Developed REST APIs using Java"
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Java",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Java"));

        assertTrue(result.unclearKeywords().isEmpty());

        assertTrue(result.missingKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Công nghệ được thể hiện trong Experience
     * cũng được sử dụng làm ngữ cảnh minh chứng.
     */
    @Test
    void shouldRecognizeEvidenceFromExperienceTechnologies() {

        String cvJson = """
                {
                    "experience": [
                        {
                            "company": "ABC Company",
                            "position": "Backend Intern",
                            "technologies": ["Docker"]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Docker",
                            "category": "TOOL"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Docker"));

        assertTrue(result.unclearKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Phân biệt keyword chưa rõ ràng và keyword thiếu.
     * Không làm thay đổi công thức Keyword Coverage.
     */
    @Test
    void shouldDistinguishUnclearAndMissingKeywords() {

        var result = analyze(
                "[\"Java\", \"Docker\"]",
                """
                        [
                            {
                                "name": "Java",
                                "category": "PROGRAMMING_LANGUAGE"
                            },
                            {
                                "name": "Docker",
                                "category": "TOOL"
                            },
                            {
                                "name": "Kubernetes",
                                "category": "TOOL"
                            }
                        ]
                        """);

        assertEquals(3, result.totalKeywords());

        assertEquals(2, result.matchedKeywords().size());

        assertEquals(2, result.unclearKeywords().size());

        assertEquals(1, result.missingKeywords().size());

        assertTrue(result.missingKeywords().contains("Kubernetes"));

        assertFalse(result.unclearKeywords().contains("Kubernetes"));

        assertEquals(66.67, result.coveragePercent());
    }

    @Test
    void shouldIncludeSoftSkillsInKeywordCoverage() {

        var result = analyze(
                "[\"Teamwork\"]",
                """
                        [
                            {
                                "name": "Teamwork",
                                "type": "REQUIRED",
                                "category": "SOFT_SKILL"
                            }
                        ]
                        """);

        assertEquals(1, result.totalKeywords());

        assertTrue(
                result.matchedKeywords().contains("Teamwork"));

        assertTrue(result.missingKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Helper tạo dữ liệu Structured CV và Structured JD.
     */
    private KeywordAnalyzer.Result analyze(
            String cvSkills,
            String jdSkills) {

        String structuredCv = "{\"skills\":" + cvSkills + "}";

        String structuredJd = "{\"skills\":" + jdSkills + "}";

        return keywordAnalyzer.analyze(
                structuredCv,
                structuredJd);
    }
}
