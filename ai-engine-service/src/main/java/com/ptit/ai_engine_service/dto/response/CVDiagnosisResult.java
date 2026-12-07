package com.ptit.ai_engine_service.dto.response;

import java.util.UUID;

public record CVDiagnosisResult(
        UUID diagnosisId,
        String auditReport,
        boolean success,
        String errorMessage) {
}