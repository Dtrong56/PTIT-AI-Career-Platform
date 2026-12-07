package com.ptit.core_platform_service.messaging.consumer;

import com.ptit.core_platform_service.config.CVDiagnosisRabbitMQConfig;
import com.ptit.core_platform_service.messaging.CVDiagnosisResult;
import com.ptit.core_platform_service.service.CVDiagnosisService;

import lombok.RequiredArgsConstructor;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CVDiagnosisMessageConsumer {

    private final CVDiagnosisService cvDiagnosisService;

    @RabbitListener(queues = CVDiagnosisRabbitMQConfig.CORE_CV_DIAGNOSIS_RESULT_QUEUE)
    public void consumeCVDiagnosisResult(
            CVDiagnosisResult result) {

        cvDiagnosisService.handleDiagnosisCompleted(result);
    }
}