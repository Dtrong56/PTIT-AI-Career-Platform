
package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.CVDiagnosisRabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.CVDiagnosisRequest;
import com.ptit.ai_engine_service.dto.response.CVDiagnosisResult;
import com.ptit.ai_engine_service.messaging.publisher.CVDiagnosisMessagePublisher;
import com.ptit.ai_engine_service.service.diagnosis.CVDiagnosisService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import com.ptit.ai_engine_service.dto.response.AITaskFailedMessage;

@Component
public class CVDiagnosisConsumer {

    private static final Logger log = LoggerFactory.getLogger(CVDiagnosisConsumer.class);

    private final CVDiagnosisService diagnosisService;
    private final CVDiagnosisMessagePublisher publisher;

    public CVDiagnosisConsumer(
            CVDiagnosisService diagnosisService,
            CVDiagnosisMessagePublisher publisher) {

        this.diagnosisService = diagnosisService;
        this.publisher = publisher;
    }

    @RabbitListener(queues = CVDiagnosisRabbitMQConfig.AI_CV_DIAGNOSIS_QUEUE)
    public void consume(CVDiagnosisRequest request) {

        if (request == null || request.diagnosisId() == null) {
            throw new IllegalArgumentException(
                    "CV Diagnosis request and diagnosisId must not be null.");
        }

        log.info(
                "Received CV Diagnosis request: diagnosisId={}, cvId={}, jdId={}",
                request.diagnosisId(),
                request.cvId(),
                request.jdId());

        try {

            if (request.cvId() == null || request.jdId() == null
                    || request.structuredCv() == null
                    || request.structuredJd() == null) {

                throw new IllegalArgumentException(
                        "CV Diagnosis request is missing required data.");
            }

            String auditReport = diagnosisService.generateAuditReport(request);

            if (auditReport == null || auditReport.isBlank()) {
                throw new IllegalStateException(
                        "CV Diagnosis generated an empty audit report.");
            }

            CVDiagnosisResult result = new CVDiagnosisResult(
                    request.diagnosisId(),
                    auditReport,
                    true,
                    null);

            publisher.sendCVDiagnosisResult(result);

            log.info(
                    "CV Diagnosis completed: diagnosisId={}",
                    request.diagnosisId());

        } catch (Exception exception) {

            log.error(
                    "CV Diagnosis failed: diagnosisId={}",
                    request.diagnosisId(),
                    exception);

            String errorMessage = exception.getMessage();

            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = "Unexpected CV Diagnosis error.";
            }

            AITaskFailedMessage failedMessage = new AITaskFailedMessage(
                    "CV_DIAGNOSIS",
                    request.diagnosisId(),
                    errorMessage);

            publisher.sendAITaskFailed(failedMessage);
        }
    }
}
