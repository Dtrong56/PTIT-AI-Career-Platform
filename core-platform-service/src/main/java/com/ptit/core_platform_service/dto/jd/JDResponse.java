package com.ptit.core_platform_service.dto.jd;

import com.ptit.core_platform_service.entity.enums.ProcessingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record JDResponse(
                UUID jdId,
                String studentId,
                String title,
                ProcessingStatus status,
                LocalDateTime createdAt,
                LocalDateTime updatedAt) {
}