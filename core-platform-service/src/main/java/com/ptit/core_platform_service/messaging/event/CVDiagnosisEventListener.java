
package com.ptit.core_platform_service.messaging.event;

import com.ptit.core_platform_service.messaging.CVDiagnosisMessageProducer;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.ptit.core_platform_service.service.CVDiagnosisService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
@RequiredArgsConstructor
public class CVDiagnosisEventListener {

    private static final Logger log = LoggerFactory.getLogger(CVDiagnosisEventListener.class);
    private final CVDiagnosisService cvDiagnosisService;
    private final CVDiagnosisMessageProducer messageProducer;

    /**
     * Chỉ gửi yêu cầu CV Diagnosis sang AI Engine
     * sau khi transaction Core Platform commit thành công.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCVDiagnosisRequested(
            CVDiagnosisRequestedEvent event) {

        try {

            // 1. Gửi request sang AI Engine.
            messageProducer.sendCVDiagnosisRequest(
                    event.request());

        } catch (Exception exception) {

            // 2. Nếu gửi thất bại, cập nhật FAILED.
            cvDiagnosisService.handleDiagnosisDispatchFailed(
                    event.request().diagnosisId(),
                    "Unable to send CV Diagnosis request to RabbitMQ.");

            log.error(
                    "Failed to publish CV Diagnosis request: diagnosisId={}",
                    event.request().diagnosisId(),
                    exception);

            return;
        }

        // 3. Chỉ cập nhật PROCESSING sau khi gửi thành công.
        cvDiagnosisService.markDiagnosisProcessing(
                event.request().diagnosisId());
    }
}