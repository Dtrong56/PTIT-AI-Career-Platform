package com.ptit.core_platform_service.messaging;

import java.util.List;
import java.util.UUID;

public record InterviewQuestionResult(
                UUID sessionId,
                List<InterviewQuestionItem> questions,
                boolean success,
                String errorMessage) {
}