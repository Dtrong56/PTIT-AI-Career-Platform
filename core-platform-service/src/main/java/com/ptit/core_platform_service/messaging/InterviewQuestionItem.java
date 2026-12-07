package com.ptit.core_platform_service.messaging;

import com.ptit.core_platform_service.entity.enums.QuestionType;

public record InterviewQuestionItem(
                Integer orderIndex,
                String content,
                QuestionType questionType,
                String targetSkill) {
}