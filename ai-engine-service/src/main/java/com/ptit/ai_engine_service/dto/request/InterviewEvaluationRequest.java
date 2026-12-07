package com.ptit.ai_engine_service.dto.request;

import com.ptit.ai_engine_service.dto.enums.QuestionType;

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