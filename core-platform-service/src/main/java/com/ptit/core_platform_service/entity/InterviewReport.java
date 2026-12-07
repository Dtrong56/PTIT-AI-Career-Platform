package com.ptit.core_platform_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "interview_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID reportId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, unique = true)
    private InterviewSession session;

    // Thang 10, trung bình trên tổng số câu của phiên (câu bỏ qua tính 0)
    private Double interviewScore;

    private Double avgTechnicalScore;

    private Double avgStructureScore;

    private Double avgClarityScore;

    // JSON array dạng String
    @Column(columnDefinition = "TEXT")
    private String strengths;

    // JSON array dạng String
    @Column(columnDefinition = "TEXT")
    private String weaknesses;

    // JSON array dạng String
    @Column(columnDefinition = "TEXT")
    private String improvementSuggestions;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
