package com.ptit.core_platform_service.messaging;

import java.util.List;
import java.util.UUID;

public record InterviewReportRequest(
                UUID sessionId,
                String jdPosition,
                List<InterviewEvaluationItem> evaluations) {
}