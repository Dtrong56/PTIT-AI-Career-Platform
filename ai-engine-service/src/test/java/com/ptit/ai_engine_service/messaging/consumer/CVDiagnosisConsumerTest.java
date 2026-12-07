package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.dto.request.CVDiagnosisRequest;
import com.ptit.ai_engine_service.dto.response.CVDiagnosisResult;
import com.ptit.ai_engine_service.dto.response.AITaskFailedMessage;
import com.ptit.ai_engine_service.messaging.publisher.CVDiagnosisMessagePublisher;
import com.ptit.ai_engine_service.service.diagnosis.CVDiagnosisService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CVDiagnosisConsumerTest {

    private CVDiagnosisService diagnosisService;
    private CVDiagnosisMessagePublisher publisher;
    private CVDiagnosisConsumer consumer;

    @BeforeEach
    void setUp() {

        diagnosisService = mock(CVDiagnosisService.class);

        publisher = mock(CVDiagnosisMessagePublisher.class);

        consumer = new CVDiagnosisConsumer(
                diagnosisService,
                publisher);
    }

    /**
     * Khi phân tích thành công, gửi kết quả về Core.
     */
    @Test
    void shouldPublishCompletedResultWhenDiagnosisSucceeds() {

        CVDiagnosisRequest request = createRequest();

        String auditReport = """
                {
                    "summary": {},
                    "keywordAnalysis": {},
                    "layoutAnalysis": {},
                    "starAnalysis": {},
                    "recommendations": []
                }
                """;

        when(diagnosisService.generateAuditReport(request))
                .thenReturn(auditReport);

        consumer.consume(request);

        ArgumentCaptor<CVDiagnosisResult> captor = ArgumentCaptor.forClass(CVDiagnosisResult.class);

        verify(publisher)
                .sendCVDiagnosisResult(captor.capture());

        CVDiagnosisResult result = captor.getValue();

        assertEquals(
                request.diagnosisId(),
                result.diagnosisId());

        assertTrue(result.success());

        assertEquals(auditReport, result.auditReport());

        assertNull(result.errorMessage());

        verify(publisher, never())
                .sendAITaskFailed(any(AITaskFailedMessage.class));
    }

    /**
     * Khi phân tích phát sinh lỗi, gửi AI_TASK_FAILED.
     */
    @Test
    void shouldPublishFailedMessageWhenDiagnosisThrowsException() {

        CVDiagnosisRequest request = createRequest();

        when(diagnosisService.generateAuditReport(request))
                .thenThrow(new IllegalStateException(
                        "Invalid STAR response"));

        consumer.consume(request);

        ArgumentCaptor<AITaskFailedMessage> captor = ArgumentCaptor.forClass(AITaskFailedMessage.class);

        verify(publisher)
                .sendAITaskFailed(captor.capture());

        AITaskFailedMessage failedMessage = captor.getValue();

        assertEquals(
                "CV_DIAGNOSIS",
                failedMessage.taskType());

        assertEquals(
                request.diagnosisId(),
                failedMessage.taskId());

        assertEquals(
                "Invalid STAR response",
                failedMessage.errorMessage());

        verify(publisher, never())
                .sendCVDiagnosisResult(any(CVDiagnosisResult.class));
    }

    /**
     * Không gửi thông báo thành công khi báo cáo rỗng.
     */
    @Test
    void shouldPublishFailureWhenAuditReportIsEmpty() {

        CVDiagnosisRequest request = createRequest();

        when(diagnosisService.generateAuditReport(request))
                .thenReturn("   ");

        consumer.consume(request);

        ArgumentCaptor<AITaskFailedMessage> captor = ArgumentCaptor.forClass(AITaskFailedMessage.class);

        verify(publisher)
                .sendAITaskFailed(captor.capture());

        AITaskFailedMessage failedMessage = captor.getValue();

        assertEquals(
                request.diagnosisId(),
                failedMessage.taskId());

        assertEquals(
                "CV Diagnosis generated an empty audit report.",
                failedMessage.errorMessage());

        verify(publisher, never())
                .sendCVDiagnosisResult(any(CVDiagnosisResult.class));
    }

    /**
     * Không nuốt exception nếu không thể gửi
     * thông báo thất bại về Core.
     */
    @Test
    void shouldPropagateExceptionWhenFailurePublishingFails() {

        CVDiagnosisRequest request = createRequest();

        when(diagnosisService.generateAuditReport(request))
                .thenThrow(new IllegalStateException(
                        "Invalid STAR response"));

        doThrow(new IllegalStateException(
                "RabbitMQ publishing failed"))
                .when(publisher)
                .sendAITaskFailed(any(AITaskFailedMessage.class));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> consumer.consume(request));

        assertEquals(
                "RabbitMQ publishing failed",
                exception.getMessage());

        verify(publisher, never())
                .sendCVDiagnosisResult(any(CVDiagnosisResult.class));
    }

    /**
     * Từ chối request không có Diagnosis ID.
     */
    @Test
    void shouldRejectRequestWithoutDiagnosisId() {

        CVDiagnosisRequest request = new CVDiagnosisRequest(
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "{}",
                "{\"skills\":[]}");

        assertThrows(
                IllegalArgumentException.class,
                () -> consumer.consume(request));

        verifyNoInteractions(diagnosisService, publisher);
    }

    /**
     * Tạo request giả lập để kiểm thử Consumer.
     */
    private CVDiagnosisRequest createRequest() {

        String structuredCv = """
                {
                    "summary": "Java Developer",
                    "skills": [
                        {"name": "Java"}
                    ]
                }
                """;

        String structuredJd = """
                {
                    "skills": [
                        {
                            "name": "Java",
                            "category": "PROGRAMMING_LANGUAGE"
                        }
                    ]
                }
                """;

        return new CVDiagnosisRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                structuredCv,
                structuredJd);
    }
}