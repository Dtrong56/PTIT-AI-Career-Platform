package com.ptit.core_platform_service.messaging;

import com.ptit.core_platform_service.config.RabbitMQConfig;
import com.ptit.core_platform_service.config.CVDiagnosisRabbitMQConfig;

import lombok.RequiredArgsConstructor;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CVDiagnosisMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Gửi yêu cầu CV Diagnosis đến AI Engine.
     */
    public void sendCVDiagnosisRequest(
            CVDiagnosisRequest request) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                CVDiagnosisRabbitMQConfig.CV_DIAGNOSIS_REQUEST,
                request);
    }
}