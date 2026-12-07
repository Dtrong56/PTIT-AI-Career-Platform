package com.ptit.core_platform_service.messaging;

import com.ptit.core_platform_service.entity.enums.QuestionType;

import java.util.UUID;

public record InterviewEvaluationRequest(
                UUID answerId,
                UUID jdId,
                String questionContent,
                QuestionType questionType,
                String targetSkill,
                String answerText,
                String structuredJd) {
}