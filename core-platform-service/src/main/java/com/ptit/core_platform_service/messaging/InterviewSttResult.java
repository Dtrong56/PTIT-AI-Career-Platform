package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record InterviewSttResult(
                UUID answerId,
                String transcript,
                boolean success,
                String errorMessage) {
}