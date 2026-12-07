package com.ptit.ai_engine_service.service.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.errors.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Gọi Gemini và nhận kết quả JSON có kiểm tra cấu trúc (BC 3.6.3).
 *
 * Retry khi:
 * - Gemini lỗi tạm thời (HTTP 429, 5xx), giống JDExtractionService.
 * - JSON trả về sai định dạng hoặc không qua validator (UC03 E2).
 *
 * Dùng cho AI Mock Interview; sau này dùng chung cho CV Diagnosis (STAR Analysis).
 */
@Component
public class LLMClient {

    private static final Logger log = LoggerFactory.getLogger(LLMClient.class);

    private static final int MAX_ATTEMPTS = 3;
    private static final long INITIAL_DELAY_MS = 1000L;

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;

    public LLMClient(ChatClient chatClient, ObjectMapper objectMapper) {
        this.chatClient = chatClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Gọi LLM với prompt văn bản.
     *
     * @param task         tên tác vụ, dùng cho log
     * @param systemPrompt chỉ dẫn hệ thống
     * @param userTemplate prompt người dùng, có thể chứa {param}
     * @param params       giá trị cho các {param}
     * @param validator    ném IllegalArgumentException nếu JSON không hợp lệ
     */
    public JsonNode callJson(
            String task,
            String systemPrompt,
            String userTemplate,
            Map<String, Object> params,
            Consumer<JsonNode> validator) {

        return callWithRetry(task, validator, () -> chatClient.prompt()
                .system(systemPrompt)
                .user(user -> user.text(userTemplate).params(params))
                .call()
                .content());
    }

    /**
     * Gọi LLM kèm file (ví dụ âm thanh cho Speech-to-Text).
     */
    public JsonNode callJsonWithMedia(
            String task,
            String systemPrompt,
            String userText,
            Media media,
            Consumer<JsonNode> validator) {

        return callWithRetry(task, validator, () -> chatClient.prompt()
                .system(systemPrompt)
                .user(user -> user.text(userText).media(media))
                .call()
                .content());
    }

    private JsonNode callWithRetry(
            String task,
            Consumer<JsonNode> validator,
            Supplier<String> call) {

        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                String content = call.get();
                JsonNode json = parseJson(content);
                validator.accept(json);
                return json;

            } catch (InvalidLLMOutputException | IllegalArgumentException invalid) {
                // JSON sai cấu trúc: gọi lại LLM
                lastError = invalid;
                log.warn("[LLM] Invalid output. task={}, attempt={}/{}, reason={}",
                        task, attempt, MAX_ATTEMPTS, invalid.getMessage());

            } catch (RuntimeException exception) {
                ApiException apiException = findApiException(exception);

                if (apiException == null || !isRetryable(apiException.code())) {
                    throw exception;
                }

                lastError = exception;
                log.warn("[LLM] Gemini temporarily unavailable. task={}, HTTP status={}, attempt={}/{}",
                        task, apiException.code(), attempt, MAX_ATTEMPTS);
            }

            if (attempt < MAX_ATTEMPTS) {
                sleep(INITIAL_DELAY_MS * (1L << (attempt - 1)));
            }
        }

        throw new IllegalStateException(
                "LLM call failed after " + MAX_ATTEMPTS + " attempts. task=" + task,
                lastError);
    }

    /**
     * Parse JSON, bỏ Markdown code fence nếu LLM vẫn thêm vào.
     */
    private JsonNode parseJson(String content) {

        if (content == null || content.isBlank()) {
            throw new InvalidLLMOutputException("Empty LLM response");
        }

        String text = content.trim();

        if (text.startsWith("```")) {
            text = text.replaceFirst("^```(?:json)?\\s*", "");
            text = text.replaceFirst("\\s*```$", "");
        }

        try {
            JsonNode json = objectMapper.readTree(text);

            if (json == null || !json.isObject()) {
                throw new InvalidLLMOutputException("LLM response is not a JSON object");
            }

            return json;

        } catch (InvalidLLMOutputException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidLLMOutputException("Cannot parse LLM response as JSON: " + e.getMessage());
        }
    }

    private void sleep(long delay) {
        try {
            Thread.sleep(delay);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM retry was interrupted.", interruptedException);
        }
    }

    private ApiException findApiException(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof ApiException apiException) {
                return apiException;
            }

            current = current.getCause();
        }

        return null;
    }

    private boolean isRetryable(int statusCode) {
        return statusCode == 429 || (statusCode >= 500 && statusCode < 600);
    }

    /**
     * Kết quả LLM không đúng cấu trúc yêu cầu.
     */
    public static class InvalidLLMOutputException extends RuntimeException {
        public InvalidLLMOutputException(String message) {
            super(message);
        }
    }
}
