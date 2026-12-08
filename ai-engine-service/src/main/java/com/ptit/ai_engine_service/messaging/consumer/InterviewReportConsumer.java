package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.InterviewReportRequest;
import com.ptit.ai_engine_service.dto.response.InterviewReportResult;
import com.ptit.ai_engine_service.messaging.publisher.AIMessagePublisher;
import com.ptit.ai_engine_service.service.interview.InterviewReportService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class InterviewReportConsumer {

        private static final Logger log = LoggerFactory.getLogger(InterviewReportConsumer.class);

        private final AIMessagePublisher publisher;
        private final InterviewReportService interviewReportService;

        public InterviewReportConsumer(
                        AIMessagePublisher publisher,
                        InterviewReportService interviewReportService) {
                this.publisher = publisher;
                this.interviewReportService = interviewReportService;
        }

        @RabbitListener(queues = RabbitMQConfig.AI_INTERVIEW_REPORT_QUEUE)
        public void consume(InterviewReportRequest request) {

                UUID sessionId = request != null
                                ? request.sessionId()
                                : null;

                long startTime = System.currentTimeMillis();

                log.info("[INTERVIEW] Report request received: sessionId={}", sessionId);

                InterviewReportResult result;

                try {
                        if (request == null) {
                                throw new IllegalArgumentException("Report request must not be null.");
                        }

                        result = interviewReportService.generate(request);

                        log.info("[INTERVIEW] Report completed: sessionId={}, interviewScore={}, durationMs={}",
                                        sessionId,
                                        result.interviewScore(),
                                        System.currentTimeMillis() - startTime);

                } catch (Exception exception) {

                        log.error("[INTERVIEW] Report failed: sessionId={}, durationMs={}, error={}",
                                        sessionId,
                                        System.currentTimeMillis() - startTime,
                                        exception.getMessage(),
                                        exception);

                        // Không có message lỗi riêng: success = false (checklist 6.3)
                        result = new InterviewReportResult(
                                        sessionId,
                                        null, null, null, null, List.of(), List.of(), List.of(), List.of(), false, exception.getMessage());
                }

                try {
                        publisher.sendInterviewReportResult(result);

                } catch (Exception exception) {
                        log.error("[INTERVIEW] Failed to publish Report result: sessionId={}",
                                        sessionId,
                                        exception);

                        throw new IllegalStateException(
                                        "Cannot publish Report result",
                                        exception);
                }
        }
}