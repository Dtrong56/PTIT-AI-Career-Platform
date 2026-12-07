
package com.ptit.ai_engine_service.service.diagnosis.star;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class STARAnalyzer {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final STARPromptBuilder starPromptBuilder;

    public STARAnalyzer(
            ChatClient chatClient,
            ObjectMapper objectMapper,
            STARPromptBuilder starPromptBuilder) {

        this.chatClient = chatClient;
        this.objectMapper = objectMapper;
        this.starPromptBuilder = starPromptBuilder;
    }

    /**
     * Phân tích nội dung CV theo mô hình STAR bằng Gemini.
     *
     * @param sectionName     tên section (Projects hoặc Experience)
     * @param structuredEntry nội dung CV cần phân tích
     * @return kết quả STAR Analysis dạng JSON
     */
    public JsonNode analyze(
            String sectionName,
            JsonNode structuredEntry) {

        if (structuredEntry == null || !structuredEntry.isObject()) {
            throw new IllegalArgumentException(
                    "CV entry must be a valid JSON object.");
        }

        try {

            // 1. Xây dựng System Prompt.
            String systemPrompt = starPromptBuilder.buildSystemPrompt();

            // 2. Xây dựng User Prompt.
            String userPrompt = starPromptBuilder.buildUserPrompt(
                    sectionName,
                    structuredEntry);

            // 3. Gửi yêu cầu đến Gemini.
            String response = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();

            // 4. Kiểm tra phản hồi.
            if (response == null || response.isBlank()) {
                throw new IllegalStateException(
                        "Gemini returned an empty response.");
            }

            // 5. Loại bỏ Markdown JSON fence nếu có.
            String cleanedResponse = removeMarkdownFence(response);

            // 6. Chuyển kết quả thành JsonNode.
            // Không chấp nhận dữ liệu thừa sau JSON hợp lệ.
            JsonNode result = objectMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(cleanedResponse);

            // 7. Kiểm tra cấu trúc JSON.
            validateResult(result);

            return result;

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Failed to parse STAR Analysis JSON response.",
                    exception);
        }
    }

    /**
     * Loại bỏ Markdown code fence.
     */
    private String removeMarkdownFence(String response) {

        String cleaned = response.trim();

        if (cleaned.startsWith("```")) {

            int firstNewLine = cleaned.indexOf('\n');

            if (firstNewLine >= 0) {
                cleaned = cleaned.substring(firstNewLine + 1);
            }

            if (cleaned.trim().endsWith("```")) {

                cleaned = cleaned.trim();

                cleaned = cleaned.substring(
                        0,
                        cleaned.length() - 3);
            }
        }

        return cleaned.trim();
    }

    /**
     * Kiểm tra cấu trúc kết quả STAR.
     */
    private void validateResult(JsonNode result) {

        if (result == null || !result.isObject()) {
            throw new IllegalStateException(
                    "STAR result must be a JSON object.");
        }

        JsonNode projectFlag = result.path("isProjectDescription");

        if (!projectFlag.isBoolean()) {
            throw new IllegalStateException(
                    "Missing or invalid isProjectDescription.");
        }

        JsonNode scopeComment = result.path("scopeComment");

        if (!scopeComment.isTextual()
                || scopeComment.asText().isBlank()) {
            throw new IllegalStateException(
                    "Missing or empty scopeComment.");
        }

        JsonNode suggestion = result.path("suggestion");

        if (!suggestion.isTextual()) {
            throw new IllegalStateException(
                    "Missing STAR suggestion.");
        }

        // Không phải nội dung dự án thì không đánh giá STAR.
        if (!projectFlag.asBoolean()) {

            if (!result.path("situation").isNull()
                    || !result.path("task").isNull()
                    || !result.path("action").isNull()
                    || !result.path("result").isNull()) {

                throw new IllegalStateException(
                        "Non-project entry must not contain STAR results.");
            }

            if (!suggestion.asText().isBlank()) {
                throw new IllegalStateException(
                        "Non-project entry must have an empty suggestion.");
            }

            return;
        }

        // Kiểm tra bốn thành phần STAR.
        validateStarComponent(result, "situation");
        validateStarComponent(result, "task");
        validateStarComponent(result, "action");
        validateStarComponent(result, "result");
    }

    /**
     * Kiểm tra trạng thái và nhận xét của từng thành phần.
     */
    private void validateStarComponent(
            JsonNode result,
            String componentName) {

        JsonNode component = result.path(componentName);

        if (!component.isObject()) {
            throw new IllegalStateException(
                    "Invalid STAR component: " + componentName);
        }

        JsonNode status = component.path("status");
        JsonNode comment = component.path("comment");

        if (!status.isTextual()) {
            throw new IllegalStateException(
                    "Missing status in " + componentName);
        }

        String statusValue = status.asText();

        if (!statusValue.equals("present")
                && !statusValue.equals("partial")
                && !statusValue.equals("missing")) {

            throw new IllegalStateException(
                    "Invalid STAR status: " + statusValue);
        }

        if (!comment.isTextual()
                || comment.asText().isBlank()) {
            throw new IllegalStateException(
                    "Missing or empty comment in " + componentName);
        }
    }
}
