package com.ptit.core_platform_service.dto.interview;

import java.time.LocalDateTime;
import java.util.UUID;

public record DashboardInterviewResult(

        UUID sessionId,

        String studentId,

        String jdPosition,

        Double interviewScore,

        LocalDateTime completedAt

) {
}