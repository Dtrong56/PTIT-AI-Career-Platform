
package com.ptit.ai_engine_service.messaging.consumer;

import com.ptit.ai_engine_service.configs.RabbitMQConfig;
import com.ptit.ai_engine_service.dto.request.CVAnalysisRequest;
import com.ptit.ai_engine_service.dto.response.CVAnalysisResult;
import com.ptit.ai_engine_service.messaging.publisher.AIMessagePublisher;
import com.ptit.ai_engine_service.service.scoring.CVJDAnalysisService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class CVAnalysisConsumer {

        private static final Logger log = LoggerFactory.getLogger(CVAnalysisConsumer.class);

        private final AIMessagePublisher publisher;
        private final CVJDAnalysisService analysisService;

        public CVAnalysisConsumer(
                        AIMessagePublisher publisher,
                        CVJDAnalysisService analysisService) {
                this.publisher = publisher;
                this.analysisService = analysisService;
        }

        @RabbitListener(queues = RabbitMQConfig.AI_ANALYSIS_QUEUE)
        public void consume(CVAnalysisRequest request) {

                UUID analysisId = request != null
                                ? request.analysisId()
                                : null;

                long startTime = System.currentTimeMillis();

                log.info(
                                "[ANALYSIS] Received request: analysisId={}, cvId={}, jdId={}",
                                analysisId,
                                request != null ? request.cvId() : null,
                                request != null ? request.jdId() : null);

                CVAnalysisResult result;

                try {
                        if (request == null) {
                                throw new IllegalArgumentException("Analysis request must not be null.");
                        }

                        log.info("[ANALYSIS] Dispatching request to CVJDAnalysisService: analysisId={}", analysisId);

                        result = analysisService.analyze(request);

                        log.info("[ANALYSIS] Analysis completed: analysisId={}, matchScore={}, semanticScore={}, skillScore={}, durationMs={}",
                                        analysisId,
                                        result.matchScore(),
                                        result.semanticScore(),
                                        result.skillScore(),
                                        System.currentTimeMillis() - startTime);

                } catch (Exception exception) {

                        log.error("[ANALYSIS] Analysis failed: analysisId={}, durationMs={}, error={}",
                                        analysisId,
                                        System.currentTimeMillis() - startTime,
                                        exception.getMessage(),
                                        exception);

                        result = new CVAnalysisResult(
                                        analysisId,
                                        null,
                                        null,
                                        null,
                                        List.of(),
                                        false,
                                        exception.getMessage());
                }

                try {
                        log.info("[ANALYSIS] Publishing analysis result: analysisId={}, success={}",
                                        analysisId,
                                        result.success());

                        publisher.sendCVAnalysisResult(result);

                        log.info("[ANALYSIS] Result published successfully: analysisId={}",
                                        analysisId);

                } catch (Exception exception) {
                        log.error("[ANALYSIS] Failed to publish result: analysisId={}",
                                        analysisId,
                                        exception);

                        throw new IllegalStateException(
                                        "Cannot publish analysis result",
                                        exception);
                }
        }
}
