package com.ptit.core_platform_service.dto.interview;

import java.util.UUID;

public record SubmitAnswerRequest(
        UUID questionId,
        String answerText) {
}