package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record CVPreprocessingRequest(
                UUID cvId,
                String studentId,
                String fileName,
                String contentType,
                byte[] fileData) {
}