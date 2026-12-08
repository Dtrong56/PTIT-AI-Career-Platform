package com.ptit.core_platform_service.messaging;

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