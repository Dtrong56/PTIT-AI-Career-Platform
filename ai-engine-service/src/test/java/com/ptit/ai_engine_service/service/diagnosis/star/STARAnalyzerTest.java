package com.ptit.ai_engine_service.service.diagnosis.star;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class STARAnalyzerTest {

    private ObjectMapper objectMapper;
    private ChatClient chatClient;
    private STARAnalyzer starAnalyzer;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        chatClient = mock(
                ChatClient.class,
                RETURNS_DEEP_STUBS);

        STARPromptBuilder promptBuilder = new STARPromptBuilder(objectMapper);

        starAnalyzer = new STARAnalyzer(
                chatClient,
                objectMapper,
                promptBuilder);
    }

    /**
     * Chấp nhận phản hồi STAR hợp lệ.
     */
    @Test
    void shouldAcceptValidStarResponse() throws Exception {

        JsonNode result = analyzeResponse(
                createValidResult().toString());

        assertTrue(
                result.path("isProjectDescription")
                        .asBoolean());

        assertEquals(
                "partial",
                result.path("situation")
                        .path("status").asText());

        assertEquals(
                "present",
                result.path("task")
                        .path("status").asText());

        assertEquals(
                "present",
                result.path("action")
                        .path("status").asText());

        assertEquals(
                "missing",
                result.path("result")
                        .path("status").asText());
    }

    /**
     * Xử lý phản hồi JSON nằm trong Markdown fence.
     */
    @Test
    void shouldAcceptJsonInsideMarkdownFence()
            throws Exception {

        String response = "```json\n"
                + createValidResult().toString()
                + "\n```";

        JsonNode result = analyzeResponse(response);

        assertTrue(
                result.path("isProjectDescription")
                        .asBoolean());
    }

    /**
     * Từ chối phản hồi rỗng.
     */
    @Test
    void shouldRejectEmptyResponse() {

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse("   "));
    }

    /**
     * Từ chối JSON sai cú pháp.
     */
    @Test
    void shouldRejectMalformedJson() {

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(
                        "{\"isProjectDescription\":"));
    }

    /**
     * Từ chối trạng thái STAR không hợp lệ.
     */
    @Test
    void shouldRejectInvalidStarStatus()
            throws Exception {

        ObjectNode response = createValidResult();

        ObjectNode situation = (ObjectNode) response.get("situation");

        situation.put("status", "unknown");

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response.toString()));
    }

    /**
     * Từ chối phản hồi thiếu một thành phần STAR.
     */
    @Test
    void shouldRejectMissingStarComponent()
            throws Exception {

        ObjectNode response = createValidResult();

        response.remove("action");

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response.toString()));
    }

    /**
     * Từ chối nhận xét STAR rỗng.
     */
    @Test
    void shouldRejectBlankStarComment()
            throws Exception {

        ObjectNode response = createValidResult();

        ObjectNode situation = (ObjectNode) response.get("situation");

        situation.put("comment", "   ");

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response.toString()));
    }

    /**
     * Từ chối scopeComment rỗng.
     */
    @Test
    void shouldRejectBlankScopeComment()
            throws Exception {

        ObjectNode response = createValidResult();

        response.put("scopeComment", "");

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response.toString()));
    }

    /**
     * Từ chối dữ liệu thừa sau JSON hợp lệ.
     */
    @Test
    void shouldRejectTrailingJson()
            throws Exception {

        String response = createValidResult().toString() + " {}";

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response));
    }

    /**
     * Chấp nhận entry không liên quan đến dự án
     * khi các thành phần STAR đều null.
     */
    @Test
    void shouldAcceptValidNonProjectResponse() {

        String response = """
                {
                    "isProjectDescription": false,
                    "scopeComment": "Không phải mô tả dự án.",
                    "situation": null,
                    "task": null,
                    "action": null,
                    "result": null,
                    "suggestion": ""
                }
                """;

        JsonNode result = analyzeResponse(response);

        assertFalse(
                result.path("isProjectDescription")
                        .asBoolean());

        assertTrue(result.path("situation").isNull());
        assertTrue(result.path("task").isNull());
        assertTrue(result.path("action").isNull());
        assertTrue(result.path("result").isNull());

        assertEquals(
                "",
                result.path("suggestion").asText());
    }

    /**
     * Entry không liên quan đến dự án
     * không được chứa kết quả STAR.
     */
    @Test
    void shouldRejectNonProjectWithStarComponents()
            throws Exception {

        ObjectNode response = createValidResult();

        response.put("isProjectDescription", false);
        response.put("suggestion", "");

        assertThrows(
                IllegalStateException.class,
                () -> analyzeResponse(response.toString()));
    }

    /**
     * Mô phỏng phản hồi Gemini và gọi STARAnalyzer thật.
     */
    private JsonNode analyzeResponse(String response) {

        when(chatClient.prompt()
                .system(anyString())
                .user(anyString())
                .call()
                .content())
                .thenReturn(response);

        ObjectNode entry = objectMapper.createObjectNode();

        entry.put("name", "Career Platform");

        entry.putArray("description")
                .add("Developed REST APIs using Java");

        return starAnalyzer.analyze(
                "Projects",
                entry);
    }

    /**
     * Tạo một phản hồi STAR hợp lệ để kiểm thử.
     */
    private ObjectNode createValidResult()
            throws Exception {

        return (ObjectNode) objectMapper.readTree("""
                {
                    "isProjectDescription": true,
                    "scopeComment": "Mô tả dự án phù hợp.",
                    "situation": {
                        "status": "partial",
                        "comment": "Bối cảnh chưa đầy đủ."
                    },
                    "task": {
                        "status": "present",
                        "comment": "Có nhiệm vụ cụ thể."
                    },
                    "action": {
                        "status": "present",
                        "comment": "Có hành động thực hiện."
                    },
                    "result": {
                        "status": "missing",
                        "comment": "Chưa mô tả kết quả."
                    },
                    "suggestion": "Bổ sung kết quả thực tế nếu có."
                }
                """);
    }
}