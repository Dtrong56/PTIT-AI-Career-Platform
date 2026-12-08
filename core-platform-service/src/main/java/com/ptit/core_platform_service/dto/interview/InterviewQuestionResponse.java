package com.ptit.core_platform_service.dto.interview;

import com.ptit.core_platform_service.entity.enums.QuestionType;

import java.util.UUID;

public record InterviewQuestionResponse(
        UUID questionId,
        Integer orderIndex,
        String content,
        QuestionType questionType,
        String targetSkill,
        InterviewAnswerResponse answer) {
}