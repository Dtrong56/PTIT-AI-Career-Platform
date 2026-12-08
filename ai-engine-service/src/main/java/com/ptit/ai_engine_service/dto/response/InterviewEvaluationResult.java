package com.ptit.ai_engine_service.dto.response;

import java.util.List;
import java.util.UUID;

public record InterviewEvaluationResult(
                UUID answerId,
                Double technicalScore,
                Double structureScore,
                Double clarityScore,
                Double totalScore,
                List<String> strengths,
                List<String> weaknesses,
                String suggestedAnswer,
                boolean success,
                String errorMessage) {
}