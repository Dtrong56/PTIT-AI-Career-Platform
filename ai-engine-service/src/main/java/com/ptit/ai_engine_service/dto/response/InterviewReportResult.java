package com.ptit.ai_engine_service.dto.response;

import java.util.List;
import java.util.UUID;

public record InterviewReportResult(
                UUID sessionId,
                Double interviewScore,
                Double avgTechnicalScore,
                Double avgStructureScore,
                Double avgClarityScore,
                List<String> strengths,
                List<String> weaknesses,
                List<String> improvementSuggestions,
                List<SuggestedAnswerItem> suggestedAnswers,
                boolean success,
                String errorMessage) {
}