package com.ptit.core_platform_service.messaging;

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