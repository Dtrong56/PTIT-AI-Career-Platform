package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record CVDiagnosisCompletedMessage(
        UUID diagnosisId,
        String auditReport) {
}