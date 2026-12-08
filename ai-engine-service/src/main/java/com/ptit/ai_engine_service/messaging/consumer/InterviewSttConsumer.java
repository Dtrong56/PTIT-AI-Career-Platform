package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.InterviewSttRequest;
import com.ptit.ai_engine_service.dto.response.InterviewSttResult;
import com.ptit.ai_engine_service.messaging.publisher.AIMessagePublisher;
import com.ptit.ai_engine_service.service.speech.SpeechToTextService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class InterviewSttConsumer {

        private static final Logger log = LoggerFactory.getLogger(InterviewSttConsumer.class);

        private final AIMessagePublisher publisher;
        private final SpeechToTextService speechToTextService;

        public InterviewSttConsumer(
                        AIMessagePublisher publisher,
                        SpeechToTextService speechToTextService) {
                this.publisher = publisher;
                this.speechToTextService = speechToTextService;
        }

        @RabbitListener(queues = RabbitMQConfig.AI_INTERVIEW_STT_QUEUE)
        public void consume(InterviewSttRequest request) {

                UUID answerId = request != null
                                ? request.answerId()
                                : null;

                long startTime = System.currentTimeMillis();

                log.info("[INTERVIEW] STT request received: answerId={}", answerId);

                InterviewSttResult result;

                try {
                        if (request == null) {
                                throw new IllegalArgumentException("STT request must not be null.");
                        }

                        result = speechToTextService.transcribe(request);

                        log.info("[INTERVIEW] STT completed: answerId={}, success={}, durationMs={}",
                                        answerId,
                                        result.success(),
                                        System.currentTimeMillis() - startTime);

                } catch (Exception exception) {

                        log.error("[INTERVIEW] STT failed: answerId={}, durationMs={}, error={}",
                                        answerId,
                                        System.currentTimeMillis() - startTime,
                                        exception.getMessage(),
                                        exception);

                        // Không có message lỗi riêng: success = false (checklist 6.3)
                        result = new InterviewSttResult(
                                        answerId,
                                        null, false, exception.getMessage());
                }

                try {
                        publisher.sendInterviewSttResult(result);

                } catch (Exception exception) {
                        log.error("[INTERVIEW] Failed to publish STT result: answerId={}",
                                        answerId,
                                        exception);

                        throw new IllegalStateException(
                                        "Cannot publish STT result",
                                        exception);
                }
        }
}