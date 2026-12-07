package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record CVDiagnosisResult(
        UUID diagnosisId,
        String auditReport,
        boolean success,
        String errorMessage) {
}