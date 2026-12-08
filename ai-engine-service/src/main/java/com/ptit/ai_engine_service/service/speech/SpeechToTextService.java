package com.ptit.ai_engine_service.service.speech;

import com.fasterxml.jackson.databind.JsonNode;
import com.ptit.ai_engine_service.dto.request.InterviewSttRequest;
import com.ptit.ai_engine_service.dto.response.InterviewSttResult;
import com.ptit.ai_engine_service.service.llm.LLMClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.content.Media;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;

import java.util.Set;

/**
 * Chuyển câu trả lời bằng giọng nói thành văn bản (BC 3.4.2, SD 4.4.4.4b).
 *
 * Dùng Gemini multimodal qua ChatClient (dùng chung GOOGLE_API_KEY), thay cho
 * STT API riêng (Whisper / Google Speech-to-Text) mà báo cáo nêu làm ví dụ.
 * Không có AudioPreprocessor / STTClient như sơ đồ: Gemini nhận trực tiếp file,
 * chỉ kiểm tra loại và dung lượng.
 *
 * Chỉ lấy nội dung câu trả lời; không đánh giá phát âm, ngữ điệu.
 */
@Service
public class SpeechToTextService {

    private static final Logger log = LoggerFactory.getLogger(SpeechToTextService.class);

    // Giới hạn dữ liệu inline của Gemini khoảng 20MB cho cả request
    private static final int MAX_AUDIO_BYTES = 15 * 1024 * 1024;

    // Định dạng âm thanh Gemini hỗ trợ chính thức
    private static final Set<String> SUPPORTED_SUBTYPES = Set.of(
            "wav", "x-wav", "mp3", "mpeg", "aiff", "aac", "ogg", "flac");

    private static final String SYSTEM_PROMPT = """
            You are a speech-to-text system.
            Transcribe the candidate's spoken answer exactly as spoken.

            Return ONLY valid JSON. Do not use Markdown code fences.

            Use exactly this JSON structure:

            {
              "transcript": "string"
            }

            RULES:
            - The speech may be in Vietnamese, English, or a mix of both.
              Keep technical terms in their original language.
            - Add normal punctuation. Do not summarize, translate or correct content.
            - If there is no recognizable speech, return an empty transcript.
            """;

    private static final String USER_TEXT = "Transcribe this interview answer.";

    private final LLMClient llmClient;

    public SpeechToTextService(LLMClient llmClient) {
        this.llmClient = llmClient;
    }

    public InterviewSttResult transcribe(InterviewSttRequest request) {

        validateRequest(request);

        MimeType mimeType = resolveMimeType(request.contentType());

        if (!SUPPORTED_SUBTYPES.contains(mimeType.getSubtype())) {
            log.warn("[INTERVIEW] Audio type {} is not in Gemini's documented formats. answerId={}",
                    mimeType, request.answerId());
        }

        Media media = new Media(mimeType, new ByteArrayResource(request.audioData()));

        JsonNode json = llmClient.callJsonWithMedia(
                "interview-stt",
                SYSTEM_PROMPT,
                USER_TEXT,
                media,
                output -> {
                    if (!output.path("transcript").isTextual()) {
                        throw new IllegalArgumentException("transcript must be a string");
                    }
                });

        String transcript = json.path("transcript").asText().trim()
                .replaceAll("[ \\t]+", " ");

        if (transcript.isBlank()) {
            // Âm thanh quá nhỏ / nhiễu (UC03 E3)
            return new InterviewSttResult(
                    request.answerId(),
                    null,
                    false,
                    "No recognizable speech in audio.");
        }

        return new InterviewSttResult(
                request.answerId(),
                transcript,
                true,
                null);
    }

    /**
     * Bỏ tham số (ví dụ "audio/webm;codecs=opus" -> "audio/webm").
     */
    private MimeType resolveMimeType(String contentType) {
        MimeType parsed = MimeTypeUtils.parseMimeType(contentType);
        return new MimeType(parsed.getType(), parsed.getSubtype());
    }

    private void validateRequest(InterviewSttRequest request) {

        if (request == null || request.answerId() == null) {
            throw new IllegalArgumentException("STT request and answerId are required.");
        }

        if (request.audioData() == null || request.audioData().length == 0) {
            throw new IllegalArgumentException("Audio data must not be empty.");
        }

        if (request.audioData().length > MAX_AUDIO_BYTES) {
            throw new IllegalArgumentException("Audio file is too large.");
        }

        if (request.contentType() == null || !request.contentType().toLowerCase().startsWith("audio/")) {
            throw new IllegalArgumentException("Content type must be audio/*.");
        }
    }
}
