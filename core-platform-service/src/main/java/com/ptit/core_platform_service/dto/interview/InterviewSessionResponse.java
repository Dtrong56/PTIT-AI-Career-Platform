package com.ptit.core_platform_service.dto.interview;

import com.ptit.core_platform_service.entity.enums.InterviewStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InterviewSessionResponse(
        UUID sessionId,
        UUID analysisId,
        String jdPosition,
        InterviewStatus status,
        Integer totalQuestions,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        List<InterviewQuestionResponse> questions) {
}