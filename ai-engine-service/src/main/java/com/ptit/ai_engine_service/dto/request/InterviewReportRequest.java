package com.ptit.ai_engine_service.dto.request;

import java.util.List;
import java.util.UUID;

public record InterviewReportRequest(
                UUID sessionId,
                String jdPosition,
                List<InterviewEvaluationItem> evaluations) {
}