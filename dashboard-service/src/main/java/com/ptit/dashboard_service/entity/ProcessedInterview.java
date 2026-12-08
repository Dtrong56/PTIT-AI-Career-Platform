package com.ptit.dashboard_service.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Đánh dấu phiên phỏng vấn đã được cộng vào thống kê,
 * tránh cộng trùng khi RabbitMQ gửi lại message (SD 4.4.6.1.3).
 */
@Entity
@Table(name = "processed_interviews")
public class ProcessedInterview {

    @Id
    private UUID sessionId;

    private LocalDateTime processedAt;

    public ProcessedInterview() {
    }

    public ProcessedInterview(
            UUID sessionId,
            LocalDateTime processedAt) {
        this.sessionId = sessionId;
        this.processedAt = processedAt;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
