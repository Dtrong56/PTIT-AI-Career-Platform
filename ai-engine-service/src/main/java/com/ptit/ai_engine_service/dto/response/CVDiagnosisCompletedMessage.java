package com.ptit.ai_engine_service.dto.response;

import java.util.UUID;

public record CVDiagnosisCompletedMessage(
        UUID diagnosisId,
        String auditReport) {
}