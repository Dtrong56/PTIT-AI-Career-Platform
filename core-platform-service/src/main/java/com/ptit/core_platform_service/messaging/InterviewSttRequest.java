package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record InterviewSttRequest(
                UUID answerId,
                String fileName,
                String contentType,
                byte[] audioData) {
}