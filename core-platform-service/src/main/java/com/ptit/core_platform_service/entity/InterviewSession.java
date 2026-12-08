package com.ptit.core_platform_service.entity;

import com.ptit.core_platform_service.entity.enums.InterviewStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "interview_sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID sessionId;

    // Phiên phỏng vấn được tạo từ một kết quả phân tích CV-JD đã COMPLETED
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id", nullable = false)
    private Analysis analysis;

    // Lưu lại vị trí của JD để gửi sang Dashboard (báo cáo gọi là jobCategory)
    @Column(length = 255)
    private String jdPosition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterviewStatus status;

    private Integer totalQuestions;

    // Đã gửi INTERVIEW_REPORT_REQUEST, tránh gửi 2 lần khi message bị gửi lại
    @Column(nullable = false)
    @Builder.Default
    private Boolean reportRequested = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<InterviewQuestion> questions = new ArrayList<>();

    @OneToOne(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private InterviewReport report;
}
