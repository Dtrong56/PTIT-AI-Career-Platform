package com.ptit.ai_engine_service.dto.response;

import java.util.UUID;

public record AITaskFailedMessage(
        String taskType,
        UUID taskId,
        String errorMessage) {
}