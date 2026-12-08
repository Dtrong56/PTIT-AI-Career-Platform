package com.ptit.ai_engine_service.dto.response;

import java.util.List;
import java.util.UUID;

public record InterviewQuestionResult(
                UUID sessionId,
                List<InterviewQuestionItem> questions,
                boolean success,
                String errorMessage) {
}