package com.ptit.ai_engine_service.dto.request;

import com.ptit.ai_engine_service.dto.response.SkillGapResult;

import java.util.List;
import java.util.UUID;

public record InterviewQuestionRequest(
                UUID sessionId,
                UUID cvId,
                UUID jdId,
                String structuredCv,
                String structuredJd,
                List<SkillGapResult> skillGaps,
                Integer numberOfQuestions) {
}