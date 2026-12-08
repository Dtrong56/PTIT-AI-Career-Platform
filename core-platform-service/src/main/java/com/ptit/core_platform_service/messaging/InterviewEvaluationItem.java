package com.ptit.core_platform_service.messaging;

import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import com.ptit.core_platform_service.entity.enums.QuestionType;

import java.util.List;
import java.util.UUID;

/**
 * Kết quả của một câu hỏi, gửi kèm INTERVIEW_REPORT_REQUEST.
 * Câu SKIPPED / STT_FAILED / EVALUATION_FAILED không có điểm và được tính 0.
 */
public record InterviewEvaluationItem(
                UUID questionId,
                Integer orderIndex,
                String questionContent,
                QuestionType questionType,
                String targetSkill,
                AnswerStatus answerStatus,
                String answerText,
                Double technicalScore,
                Double structureScore,
                Double clarityScore,
                Double totalScore,
                List<String> strengths,
                List<String> weaknesses,
                String suggestedAnswer) {
}