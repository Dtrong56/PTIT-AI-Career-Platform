
package com.ptit.ai_engine_service.vector.service;

import com.google.genai.errors.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CVVectorService {

    private static final Logger log = LoggerFactory.getLogger(CVVectorService.class);

    private static final int MAX_ATTEMPTS = 3;
    private static final long INITIAL_DELAY_MS = 1000L;

    private static final List<String> CV_CONTENT_TYPES = List.of(
            "SUMMARY",
            "EDUCATION",
            "EXPERIENCE",
            "PROJECTS",
            "SKILLS",
            "CERTIFICATIONS",
            "LANGUAGES");

    private final VectorStore vectorStore;

    public CVVectorService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Cập nhật toàn bộ vector của CV.
     *
     * 1. Validate dữ liệu.
     * 2. Tạo danh sách ID vector cũ.
     * 3. Xóa vector cũ.
     * 4. Thêm Document mới với cơ chế retry.
     */
    public void saveCVVectors(UUID cvId, List<Document> documents) {

        if (cvId == null) {
            throw new IllegalArgumentException(
                    "cvId must not be null.");
        }

        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "No documents available for CV embedding: " + cvId);
        }

        // 1. Tạo danh sách ID vector cũ.
        List<String> oldDocumentIds = new ArrayList<>();

        for (String contentType : CV_CONTENT_TYPES) {
            oldDocumentIds.add(
                    EmbeddingServiceDocumentId.create(cvId, contentType));
        }

        // 2. Xóa vector cũ.
        vectorStore.delete(oldDocumentIds);

        // 3. Tạo embedding và lưu Document mới, có retry.
        addDocumentsWithRetry(cvId, documents);
    }

    /**
     * Thực hiện embedding và lưu Document vào VectorStore.
     * Retry khi gặp lỗi tạm thời từ API hoặc kết nối.
     */
    private void addDocumentsWithRetry(
            UUID cvId,
            List<Document> documents) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                log.info(
                        "Adding CV vectors. cvId={}, attempt={}/{}",
                        cvId,
                        attempt,
                        MAX_ATTEMPTS);

                vectorStore.add(documents);

                log.info(
                        "Successfully added CV vectors. cvId={}",
                        cvId);

                return;

            } catch (RuntimeException ex) {

                if (!isRetryable(ex) || attempt == MAX_ATTEMPTS) {
                    log.error(
                            "Failed to add CV vectors. cvId={}, attempt={}",
                            cvId,
                            attempt,
                            ex);

                    throw ex;
                }

                long delay = INITIAL_DELAY_MS * (1L << (attempt - 1));

                log.warn(
                        "Temporary error while adding CV vectors. "
                                + "cvId={}, attempt={}/{}, retrying after {} ms",
                        cvId,
                        attempt,
                        MAX_ATTEMPTS,
                        delay,
                        ex);

                try {
                    Thread.sleep(delay);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "CV vector retry was interrupted. cvId=" + cvId,
                            interruptedException);
                }
            }
        }
    }

    /**
     * Chỉ retry các lỗi có khả năng tạm thời.
     */
    private boolean isRetryable(Throwable exception) {

        Throwable current = exception;

        while (current != null) {

            // Lỗi từ Google GenAI API.
            if (current instanceof ApiException apiException) {

                int statusCode = apiException.code();

                return statusCode == 429
                        || (statusCode >= 500 && statusCode < 600);
            }

            // Lỗi kết nối hoặc timeout.
            if (current instanceof ResourceAccessException
                    || current instanceof SocketTimeoutException
                    || current instanceof ConnectException
                    || current instanceof IOException) {

                return true;
            }

            current = current.getCause();
        }

        return false;
    }

    /**
     * Tạo ID ổn định cho từng phân đoạn CV.
     */
    private static class EmbeddingServiceDocumentId {

        private static String create(UUID cvId, String contentType) {
            return UUID.nameUUIDFromBytes(
                    ("CV_" + cvId + "_" + contentType)
                            .getBytes(StandardCharsets.UTF_8))
                    .toString();
        }
    }
}
