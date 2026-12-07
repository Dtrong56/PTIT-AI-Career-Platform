package com.ptit.core_platform_service.entity;

import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import com.ptit.core_platform_service.entity.enums.AnswerType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "interview_answers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InterviewAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID answerId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, unique = true)
    private InterviewQuestion question;

    @Enumerated(EnumType.STRING)
    private AnswerType answerType;

    // Văn bản dùng để chấm: câu trả lời văn bản hoặc transcript đã được sinh viên xác nhận
    @Column(columnDefinition = "TEXT")
    private String answerText;

    // Văn bản gốc do STT trả về
    @Column(columnDefinition = "TEXT")
    private String transcript;

    private String audioPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnswerStatus status;

    // Rubric (BC 3.4.4): technical 0-4, structure 0-3, clarity 0-3, tổng 0-10
    private Double technicalScore;

    private Double structureScore;

    private Double clarityScore;

    private Double totalScore;

    // JSON array dạng String
    @Column(columnDefinition = "TEXT")
    private String strengths;

    // JSON array dạng String
    @Column(columnDefinition = "TEXT")
    private String weaknesses;

    @Column(columnDefinition = "TEXT")
    private String suggestedAnswer;

    private LocalDateTime answeredAt;

    private LocalDateTime evaluatedAt;
}
