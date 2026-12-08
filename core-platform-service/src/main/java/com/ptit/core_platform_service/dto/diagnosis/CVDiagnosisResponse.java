
package com.ptit.core_platform_service.dto.diagnosis;

import tools.jackson.databind.JsonNode;
import com.ptit.core_platform_service.entity.enums.CVDiagnosisStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record CVDiagnosisResponse(
        UUID diagnosisId,
        UUID cvId,
        UUID jdId,
        CVDiagnosisStatus status,
        JsonNode auditReport,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {
}
