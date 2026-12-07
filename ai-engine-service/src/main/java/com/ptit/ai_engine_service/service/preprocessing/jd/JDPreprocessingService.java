package com.ptit.ai_engine_service.service.preprocessing.jd;

import com.ptit.ai_engine_service.dto.request.JDPreprocessingRequest;
import com.ptit.ai_engine_service.dto.response.JDPreprocessingData;
import com.ptit.ai_engine_service.dto.response.JDPreprocessingResult;
import com.ptit.ai_engine_service.service.embedding.EmbeddingService;
import com.ptit.ai_engine_service.service.extraction.jd.JDExtractionService;
import com.ptit.ai_engine_service.service.normalization.jd.JDNormalizationService;
import com.ptit.ai_engine_service.vector.service.JDVectorService;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class JDPreprocessingService {

        private static final Logger log = LoggerFactory.getLogger(JDPreprocessingService.class);
        private final JDExtractionService extractionService;
        private final JDNormalizationService normalizationService;
        private final EmbeddingService embeddingService;
        private final JDVectorService jdVectorService;

        public JDPreprocessingService(
                        JDExtractionService extractionService,
                        JDNormalizationService normalizationService,
                        EmbeddingService embeddingService,
                        JDVectorService jdVectorService) {

                this.extractionService = extractionService;
                this.normalizationService = normalizationService;
                this.embeddingService = embeddingService;
                this.jdVectorService = jdVectorService;
        }

        public JDPreprocessingResult preprocess(
                        JDPreprocessingRequest request) throws Exception {

                long startTime = System.currentTimeMillis();

                log.info("========== START JD PREPROCESSING ==========");

                // Validate request
                log.info("[STEP 0] Validating JD request...");

                if (request == null || request.jdId() == null) {
                        throw new IllegalArgumentException(
                                        "JD request and jdId must not be null.");
                }

                if (request.rawContent() == null || request.rawContent().isBlank()) {
                        throw new IllegalArgumentException(
                                        "JD raw content must not be empty.");
                }

                log.info("[STEP 0] Validation successful. jdId={}", request.jdId());

                // Step 1: Extract using Gemini
                log.info("[STEP 1] Calling Gemini to extract JD information...");

                long extractionStart = System.currentTimeMillis();

                String extractedJson = extractionService.extract(request.rawContent());

                log.info("[STEP 1] Gemini extraction completed in {} ms",
                                System.currentTimeMillis() - extractionStart);

                if (extractedJson == null || extractedJson.isBlank()) {
                        throw new IllegalStateException(
                                        "Gemini returned an empty extraction result.");
                }

                log.info("[STEP 1] Extracted JD JSON:\n{}", extractedJson);
                log.info("[STEP 1] Extraction successful. Result length={} characters",
                                extractedJson.length());

                // Step 2: Normalize
                log.info("[STEP 2] Normalizing extracted JD data...");

                long normalizationStart = System.currentTimeMillis();

                JDPreprocessingData preprocessingData = normalizationService.normalize(extractedJson);

                log.info("[STEP 2] Normalization completed in {} ms",
                                System.currentTimeMillis() - normalizationStart);

                if (preprocessingData == null) {
                        throw new IllegalStateException(
                                        "JD normalization returned an empty result.");
                }

                String jdPosition = preprocessingData.jdPosition();
                String structuredContent = preprocessingData.structuredContent();

                if (structuredContent == null || structuredContent.isBlank()) {
                        throw new IllegalStateException(
                                        "Normalized JD content must not be empty.");
                }

                log.info("[STEP 2] Normalization successful. Position={}",
                                jdPosition);

                // Step 3: Create documents
                log.info("[STEP 3] Creating documents for embedding...");

                long documentStart = System.currentTimeMillis();

                List<Document> documents = embeddingService.createJDDocuments(
                                request.jdId(),
                                structuredContent);

                log.info("[STEP 3] Document creation completed in {} ms",
                                System.currentTimeMillis() - documentStart);

                if (documents == null || documents.isEmpty()) {
                        throw new IllegalStateException(
                                        "No embedding documents were generated for JD: "
                                                        + request.jdId());
                }

                log.info("[STEP 3] Created {} documents", documents.size());

                // Step 4: Save vectors to Qdrant
                log.info("[STEP 4] Generating embeddings and saving vectors to Qdrant...");

                long vectorStart = System.currentTimeMillis();

                jdVectorService.saveJDVectors(request.jdId(), documents);

                log.info("[STEP 4] Vector saving completed in {} ms",
                                System.currentTimeMillis() - vectorStart);

                // Step 5: Success
                long totalTime = System.currentTimeMillis() - startTime;

                log.info("[STEP 5] JD preprocessing completed successfully.");
                log.info("========== JD PREPROCESSING SUCCESS | jdId={} | totalTime={} ms ==========",
                                request.jdId(), totalTime);

                return new JDPreprocessingResult(
                                request.jdId(),
                                jdPosition,
                                structuredContent,
                                true,
                                null);

        }
}