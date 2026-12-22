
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
        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().contains("JavaScript"));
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

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().contains("React"));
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

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().contains("Spring Framework"));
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

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().contains("C++"));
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

        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().contains(".NET"));
        assertTrue(result.missingKeywords().isEmpty());
    }

    /**
     * Kiểm tra Keyword Coverage.
     *
     * JD: JavaScript, React, Java.
     * CV: JS, React.js.
     *
     * Kết quả: 2/3 = 66.67%.
     * 2 UNCLEAR, 1 MISSING, 0 MATCHED.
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

        assertEquals(0, result.matchedKeywords().size());
        assertEquals(2, result.unclearKeywords().size());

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

        assertFalse(result.matchedKeywords().contains("Java"));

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
     * Technologies giúp nhận diện keyword nhưng không được
     * sử dụng làm ngữ cảnh minh chứng.
     */
    @Test
    void shouldMarkKeywordAsUnclearWhenOnlyListedInExperienceTechnologies() {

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

        assertFalse(result.matchedKeywords().contains("Docker"));

        assertTrue(result.unclearKeywords().contains("Docker"));

        assertTrue(result.missingKeywords().isEmpty());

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

        assertEquals(0, result.matchedKeywords().size());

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

        assertTrue(result.matchedKeywords().isEmpty());

        assertTrue(result.unclearKeywords().contains("Teamwork"));

        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Keyword chỉ xuất hiện trong Projects.technologies
     * được nhận diện nhưng chưa được xem là minh chứng.
     */
    @Test
    void shouldMarkKeywordAsUnclearWhenOnlyListedInProjectTechnologies() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Backend Project",
                            "role": "Backend Developer",
                            "technologies": ["Java"]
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

        assertFalse(result.matchedKeywords().contains("Java"));
        assertTrue(result.unclearKeywords().contains("Java"));

        assertTrue(result.missingKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldMarkKeywordAsUnclearWhenFoundInEducationDetails() {

        String cvJson = """
                {
                    "education": [
                        {
                            "school": "PTIT",
                            "major": "Information Technology",
                            "details": [
                                "Completed Java programming coursework"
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

        var result = keywordAnalyzer.analyze(
                cvJson,
                jdJson);

        assertEquals(1, result.totalKeywords());

        assertTrue(result.matchedKeywords().isEmpty());

        assertTrue(result.unclearKeywords().contains("Java"));

        assertTrue(result.missingKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeLanguageFromLanguagesSection() {

        String cvJson = """
                {
                    "languages": [
                        {
                            "name": "English",
                            "proficiency": "B2"
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "English",
                            "type": "REQUIRED",
                            "category": "OTHER"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("English"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeCertificationAsKeywordEvidence() {

        String cvJson = """
                {
                    "certifications": [
                        {
                            "name": "AWS Certified Cloud Practitioner",
                            "issuer": "Amazon Web Services",
                            "date": "2026"
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "AWS",
                            "type": "REQUIRED",
                            "category": "PLATFORM"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("AWS"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchGoLanguageWhenOnlyCommonVerbAppearsInSummary() {

        String cvJson = """
                {
                    "summary": "I want to go through new challenges and learn quickly."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Go",
                            "type": "REQUIRED",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Go"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());

        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchGoLanguageWhenCapitalizedGoIsUsedAsCommonVerb() {

        String cvJson = """
                {
                    "summary": "Go through challenging tasks and learn quickly."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Go",
                            "type": "REQUIRED",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Go"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());

        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeGoFromExplicitSkillsSection() {

        String cvJson = """
                {
                    "skills": [
                        {"name": "Go"}
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Go",
                            "type": "REQUIRED",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.unclearKeywords().contains("Go"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeGolangAliasFromExplicitSkillsSection() {

        String cvJson = """
                {
                    "skills": [
                        {"name": "Golang"}
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Go",
                            "type": "REQUIRED",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.unclearKeywords().contains("Go"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeGoWhenUsedInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Backend API",
                            "description": [
                                "Developed backend services using Go"
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Go",
                            "type": "REQUIRED",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Go"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchRestApiWhenRestIsUsedAsCommonWord() {

        String cvJson = """
                {
                    "summary": "The rest of the team worked on other tasks."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "REST API",
                            "type": "REQUIRED",
                            "category": "OTHER"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("REST API"));
        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());

        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchOracleDatabaseWhenOracleIsCompanyName() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Business Application",
                            "description": [
                                "Worked with the Oracle Corporation team on internal applications."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Oracle Database",
                            "type": "REQUIRED",
                            "category": "DATABASE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Oracle Database"));
        assertTrue(result.matchedKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());

        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeRestApiInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Backend API",
                            "description": [
                                "Designed and implemented REST API endpoints using Spring Boot."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "REST API",
                            "type": "REQUIRED",
                            "category": "OTHER"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("REST API"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeOracleDatabaseInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Database Management",
                            "description": [
                                "Used Oracle Database to design relational schemas and queries."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Oracle Database",
                            "type": "REQUIRED",
                            "category": "DATABASE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Oracle Database"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());

        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeRestAliasFromExplicitSkillsSection() {

        String cvJson = """
                {
                    "skills": [
                        {"name": "REST"}
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "REST API",
                            "category": "OTHER"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.unclearKeywords().contains("REST API"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeOracleAliasFromExplicitSkillsSection() {

        String cvJson = """
                {
                    "skills": [
                        {"name": "Oracle"}
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Oracle Database",
                            "category": "DATABASE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.unclearKeywords().contains("Oracle Database"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeRestfulWebServicesInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Backend Platform",
                            "description": [
                                "Designed and implemented RESTful Web Services."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "REST API",
                            "category": "OTHER"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("REST API"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeOracleDbInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Database Management",
                            "description": [
                                "Used Oracle DB to manage relational data and queries."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {
                            "name": "Oracle Database",
                            "category": "DATABASE"
                        }
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Oracle Database"));
        assertTrue(result.missingKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchReactWhenUsedAsCommonVerb() {

        String cvJson = """
                {
                    "summary": "I react quickly to feedback and changing requirements."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "React", "category": "FRAMEWORK"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("React"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchExpressWhenUsedAsCommonVerb() {

        String cvJson = """
                {
                    "summary": "I express ideas clearly and communicate with stakeholders."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Express.js", "category": "FRAMEWORK"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Express.js"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchSwiftWhenUsedAsCommonAdjective() {

        String cvJson = """
                {
                    "summary": "I provide swift responses to customer requests."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Swift", "category": "PROGRAMMING_LANGUAGE"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Swift"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchSpringFrameworkWhenUsedAsCommonWord() {

        String cvJson = """
                {
                    "summary": "I worked during the spring semester and collaborated with classmates."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Spring Framework", "category": "FRAMEWORK"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Spring Framework"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldNotMatchJavaWhenUsedAsGeographicalName() {

        String cvJson = """
                {
                    "summary": "I visited Java island during a university field trip."
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Java", "category": "PROGRAMMING_LANGUAGE"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.missingKeywords().contains("Java"));
        assertTrue(result.unclearKeywords().isEmpty());
        assertTrue(result.matchedKeywords().isEmpty());
        assertEquals(0.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeExpressAliasInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "Backend API",
                            "description": [
                                "Implemented backend routes and REST APIs using Express."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Express.js", "category": "FRAMEWORK"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Express.js"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    @Test
    void shouldRecognizeSwiftInProjectDescription() {

        String cvJson = """
                {
                    "projects": [
                        {
                            "name": "iOS Application",
                            "description": [
                                "Developed an iOS application using Swift."
                            ]
                        }
                    ]
                }
                """;

        String jdJson = """
                {
                    "skills": [
                        {"name": "Swift", "category": "PROGRAMMING_LANGUAGE"}
                    ]
                }
                """;

        var result = keywordAnalyzer.analyze(cvJson, jdJson);

        assertTrue(result.matchedKeywords().contains("Swift"));
        assertTrue(result.missingKeywords().isEmpty());
        assertTrue(result.unclearKeywords().isEmpty());
        assertEquals(100.0, result.coveragePercent());
    }

    /**
     * Helper tạo dữ liệu Structured CV và Structured JD.
     */
    private KeywordAnalyzer.Result analyze(
            String cvSkills,
            String jdSkills) {

        try {
            ObjectMapper mapper = new ObjectMapper();

            // Đọc danh sách kỹ năng CV.
            var cvSkillNodes = mapper.readTree(cvSkills);

            if (cvSkillNodes == null || !cvSkillNodes.isArray()) {
                throw new IllegalArgumentException(
                        "CV skills must be a JSON array.");
            }

            // Chuyển phần tử dạng chuỗi thành object
            // để phù hợp với cấu trúc Structured CV.
            var structuredCvSkills = mapper.createArrayNode();

            for (var skill : cvSkillNodes) {

                if (skill.isTextual()) {
                    structuredCvSkills.addObject()
                            .put("name", skill.asText());
                } else {
                    structuredCvSkills.add(skill);
                }
            }

            var cvRoot = mapper.createObjectNode();
            cvRoot.set("skills", structuredCvSkills);

            String structuredCv = mapper.writeValueAsString(cvRoot);

            String structuredJd = "{\"skills\":" + jdSkills + "}";

            return keywordAnalyzer.analyze(
                    structuredCv,
                    structuredJd);

        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Cannot build test CV data.",
                    exception);
        }
    }
}
