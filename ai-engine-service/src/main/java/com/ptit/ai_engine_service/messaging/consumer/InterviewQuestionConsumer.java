package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.InterviewQuestionRequest;
import com.ptit.ai_engine_service.dto.response.InterviewQuestionResult;
import com.ptit.ai_engine_service.messaging.publisher.AIMessagePublisher;
import com.ptit.ai_engine_service.service.interview.QuestionGenerationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class InterviewQuestionConsumer {

        private static final Logger log = LoggerFactory.getLogger(InterviewQuestionConsumer.class);

        private final AIMessagePublisher publisher;
        private final QuestionGenerationService questionGenerationService;

        public InterviewQuestionConsumer(
                        AIMessagePublisher publisher,
                        QuestionGenerationService questionGenerationService) {
                this.publisher = publisher;
                this.questionGenerationService = questionGenerationService;
        }

        @RabbitListener(queues = RabbitMQConfig.AI_INTERVIEW_QUESTION_QUEUE)
        public void consume(InterviewQuestionRequest request) {

                UUID sessionId = request != null
                                ? request.sessionId()
                                : null;

                long startTime = System.currentTimeMillis();

                log.info("[INTERVIEW] Question generation request received: sessionId={}", sessionId);

                InterviewQuestionResult result;

                try {
                        if (request == null) {
                                throw new IllegalArgumentException("Question generation request must not be null.");
                        }

                        result = questionGenerationService.generate(request);

                        log.info("[INTERVIEW] Question generation completed: sessionId={}, questions={}, durationMs={}",
                                        sessionId,
                                        result.questions().size(),
                                        System.currentTimeMillis() - startTime);

                } catch (Exception exception) {

                        log.error("[INTERVIEW] Question generation failed: sessionId={}, durationMs={}, error={}",
                                        sessionId,
                                        System.currentTimeMillis() - startTime,
                                        exception.getMessage(),
                                        exception);

                        // Không có message lỗi riêng: success = false (checklist 6.3)
                        result = new InterviewQuestionResult(
                                        sessionId,
                                        null, false, exception.getMessage());
                }

                try {
                        publisher.sendInterviewQuestionResult(result);

                } catch (Exception exception) {
                        log.error("[INTERVIEW] Failed to publish Question generation result: sessionId={}",
                                        sessionId,
                                        exception);

                        throw new IllegalStateException(
                                        "Cannot publish Question generation result",
                                        exception);
                }
        }
}