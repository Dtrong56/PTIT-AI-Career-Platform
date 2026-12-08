package com.ptit.ai_engine_service.dto.request;

import java.util.UUID;

public record InterviewSttRequest(
                UUID answerId,
                String fileName,
                String contentType,
                byte[] audioData) {
}