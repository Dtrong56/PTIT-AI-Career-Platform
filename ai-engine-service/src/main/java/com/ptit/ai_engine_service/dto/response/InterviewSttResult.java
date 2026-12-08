package com.ptit.ai_engine_service.dto.response;

import java.util.UUID;

public record InterviewSttResult(
                UUID answerId,
                String transcript,
                boolean success,
                String errorMessage) {
}