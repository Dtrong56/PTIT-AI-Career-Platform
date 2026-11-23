package com.ptit.core_platform_service.dto.cv;

import com.ptit.core_platform_service.entity.enums.ProcessingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record CVResponse(
                UUID cvId,
                String studentId,
                ProcessingStatus status,
                LocalDateTime createdAt,
                LocalDateTime updatedAt) {
}