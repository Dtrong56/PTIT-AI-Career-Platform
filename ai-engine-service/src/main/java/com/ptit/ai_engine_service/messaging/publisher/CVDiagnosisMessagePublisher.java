
package com.ptit.ai_engine_service.messaging.publisher;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.response.CVDiagnosisResult;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import com.ptit.ai_engine_service.configs.CVDiagnosisRabbitMQConfig;
import com.ptit.ai_engine_service.dto.response.AITaskFailedMessage;

@Component
public class CVDiagnosisMessagePublisher {

    private final RabbitTemplate rabbitTemplate;

    // Constructor injection
    public CVDiagnosisMessagePublisher(
            RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Gửi kết quả CV Diagnosis về Core Platform.
     */
    public void sendCVDiagnosisResult(
            CVDiagnosisResult result) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                CVDiagnosisRabbitMQConfig.CV_DIAGNOSIS_COMPLETED,
                result);

    }

    /**
     * Gửi thông báo tác vụ AI thất bại về Core Platform.
     */
    public void sendAITaskFailed(AITaskFailedMessage message) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                CVDiagnosisRabbitMQConfig.AI_TASK_FAILED,
                message);
    }
}
