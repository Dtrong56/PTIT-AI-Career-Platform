package com.ptit.ai_engine_service.dto.response;

import com.ptit.ai_engine_service.dto.enums.QuestionType;

public record InterviewQuestionItem(
                Integer orderIndex,
                String content,
                QuestionType questionType,
                String targetSkill) {
}