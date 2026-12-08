package com.ptit.core_platform_service.dto.interview;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InterviewReportResponse(
        UUID sessionId,
        String jdPosition,
        Double interviewScore,
        Double avgTechnicalScore,
        Double avgStructureScore,
        Double avgClarityScore,
        List<String> strengths,
        List<String> weaknesses,
        List<String> improvementSuggestions,
        LocalDateTime createdAt,
        List<InterviewQuestionResponse> questions) {
}