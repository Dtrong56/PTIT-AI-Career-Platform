
package com.ptit.core_platform_service.entity;

import com.ptit.core_platform_service.entity.enums.CVDiagnosisStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cv_diagnoses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CVDiagnosis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID diagnosisId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cv_id", nullable = false)
    private CV cv;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jd_id", nullable = false)
    private JD jd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CVDiagnosisStatus status;

    @Column(columnDefinition = "TEXT")
    private String auditReport;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;
}
