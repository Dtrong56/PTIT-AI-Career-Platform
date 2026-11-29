package com.ptit.core_platform_service.dto.jd;

import com.ptit.core_platform_service.entity.enums.ProcessingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record JDDetailResponse(
        UUID jdId,
        String title,
        String jdPosition,
        String rawContent,
        String structuredContent,
        ProcessingStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}