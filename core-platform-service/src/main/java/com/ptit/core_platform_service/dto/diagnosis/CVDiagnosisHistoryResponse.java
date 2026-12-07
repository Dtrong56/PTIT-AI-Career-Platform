package com.ptit.core_platform_service.dto.diagnosis;

import com.ptit.core_platform_service.entity.enums.CVDiagnosisStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record CVDiagnosisHistoryResponse(
        UUID diagnosisId,
        UUID cvId,
        UUID jdId,
        String jdTitle,
        CVDiagnosisStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {
}