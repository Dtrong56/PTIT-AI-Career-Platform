package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.InterviewEvaluationRequest;
import com.ptit.ai_engine_service.dto.response.InterviewEvaluationResult;
import com.ptit.ai_engine_service.messaging.publisher.AIMessagePublisher;
import com.ptit.ai_engine_service.service.interview.AnswerEvaluationService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class InterviewEvaluationConsumer {

        private static final Logger log = LoggerFactory.getLogger(InterviewEvaluationConsumer.class);

        private final AIMessagePublisher publisher;
        private final AnswerEvaluationService answerEvaluationService;

        public InterviewEvaluationConsumer(
                        AIMessagePublisher publisher,
                        AnswerEvaluationService answerEvaluationService) {
                this.publisher = publisher;
                this.answerEvaluationService = answerEvaluationService;
        }

        @RabbitListener(queues = RabbitMQConfig.AI_INTERVIEW_EVALUATION_QUEUE)
        public void consume(InterviewEvaluationRequest request) {

                UUID answerId = request != null
                                ? request.answerId()
                                : null;

                long startTime = System.currentTimeMillis();

                log.info("[INTERVIEW] Evaluation request received: answerId={}", answerId);

                InterviewEvaluationResult result;

                try {
                        if (request == null) {
                                throw new IllegalArgumentException("Evaluation request must not be null.");
                        }

                        result = answerEvaluationService.evaluate(request);

                        log.info("[INTERVIEW] Evaluation completed: answerId={}, totalScore={}, durationMs={}",
                                        answerId,
                                        result.totalScore(),
                                        System.currentTimeMillis() - startTime);

                } catch (Exception exception) {

                        log.error("[INTERVIEW] Evaluation failed: answerId={}, durationMs={}, error={}",
                                        answerId,
                                        System.currentTimeMillis() - startTime,
                                        exception.getMessage(),
                                        exception);

                        // Không có message lỗi riêng: success = false (checklist 6.3)
                        result = new InterviewEvaluationResult(
                                        answerId,
                                        null, null, null, null, List.of(), List.of(), null, false, exception.getMessage());
                }

                try {
                        publisher.sendInterviewEvaluationResult(result);

                } catch (Exception exception) {
                        log.error("[INTERVIEW] Failed to publish Evaluation result: answerId={}",
                                        answerId,
                                        exception);

                        throw new IllegalStateException(
                                        "Cannot publish Evaluation result",
                                        exception);
                }
        }
}