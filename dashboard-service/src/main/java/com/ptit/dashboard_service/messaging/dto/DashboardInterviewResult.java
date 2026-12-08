package com.ptit.dashboard_service.messaging.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record DashboardInterviewResult(
                UUID sessionId,
                String studentId,
                String jdPosition,
                Double interviewScore,
                LocalDateTime completedAt) {
}
