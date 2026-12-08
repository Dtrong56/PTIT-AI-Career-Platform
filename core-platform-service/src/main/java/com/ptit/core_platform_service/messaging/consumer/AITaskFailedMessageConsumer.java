package com.ptit.core_platform_service.messaging.consumer;

import com.ptit.core_platform_service.config.CVDiagnosisRabbitMQConfig;
import com.ptit.core_platform_service.messaging.AITaskFailedMessage;
import com.ptit.core_platform_service.service.CVDiagnosisService;

import lombok.RequiredArgsConstructor;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AITaskFailedMessageConsumer {

    private final CVDiagnosisService cvDiagnosisService;

    @RabbitListener(queues = CVDiagnosisRabbitMQConfig.CORE_AI_TASK_FAILED_QUEUE)
    public void consume(AITaskFailedMessage message) {

        if (message == null || message.taskId() == null) {
            throw new IllegalArgumentException(
                    "AI task failed message and taskId must not be null.");
        }

        if (!"CV_DIAGNOSIS".equals(message.taskType())) {
            return;
        }

        cvDiagnosisService.handleDiagnosisFailed(
                message.taskId(),
                message.errorMessage());
    }
}