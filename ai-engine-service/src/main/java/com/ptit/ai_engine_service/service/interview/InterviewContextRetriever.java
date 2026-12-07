package com.ptit.ai_engine_service.service.interview;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Truy xuất ngữ cảnh (RAG) cho sinh câu hỏi và chấm câu trả lời (BC 3.7.2).
 *
 * Hiện chỉ có chunk CV/JD do EmbeddingService lưu trong Qdrant
 * (metadata: documentType, jdId, cvId, contentType). Chưa có kho kiến thức
 * chuyên môn (BC 3.7.1, mục 6.2 #8 trong checklist).
 *
 * Lỗi hoặc không có dữ liệu: trả chuỗi rỗng, tác vụ vẫn chạy tiếp
 * với CV/JD có cấu trúc trong message.
 */
@Component
public class InterviewContextRetriever {

    private static final Logger log = LoggerFactory.getLogger(InterviewContextRetriever.class);

    private static final int DEFAULT_TOP_K = 4;

    private final VectorStore vectorStore;

    public InterviewContextRetriever(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Tìm các đoạn JD liên quan đến truy vấn.
     */
    public String retrieveJdContext(UUID jdId, String query) {

        if (jdId == null || query == null || query.isBlank()) {
            return "";
        }

        try {
            List<Document> documents = vectorStore.similaritySearch(
                    SearchRequest.builder()
                            .query(query)
                            .topK(DEFAULT_TOP_K)
                            .filterExpression("documentType == 'JD' && jdId == '" + jdId + "'")
                            .build());

            if (documents == null || documents.isEmpty()) {
                return "";
            }

            return documents.stream()
                    .map(Document::getText)
                    .filter(text -> text != null && !text.isBlank())
                    .collect(Collectors.joining("\n---\n"));

        } catch (RuntimeException exception) {
            log.warn("[INTERVIEW] RAG retrieval failed, continue without context. jdId={}, error={}",
                    jdId, exception.getMessage());
            return "";
        }
    }
}
