package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record AITaskFailedMessage(
        String taskType,
        UUID taskId,
        String errorMessage) {
}