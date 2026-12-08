package com.ptit.core_platform_service.dto.interview;

import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import com.ptit.core_platform_service.entity.enums.AnswerType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InterviewAnswerResponse(
        UUID answerId,
        UUID questionId,
        AnswerType answerType,
        AnswerStatus status,
        String transcript,
        String answerText,
        Double technicalScore,
        Double structureScore,
        Double clarityScore,
        Double totalScore,
        List<String> strengths,
        List<String> weaknesses,
        String suggestedAnswer,
        LocalDateTime answeredAt,
        LocalDateTime evaluatedAt) {
}