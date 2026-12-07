package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.entity.CVDiagnosis;
import com.ptit.core_platform_service.entity.enums.CVDiagnosisStatus;
import com.ptit.core_platform_service.messaging.CVDiagnosisResult;
import com.ptit.core_platform_service.repository.CVDiagnosisRepository;
import com.ptit.core_platform_service.repository.CVRepository;
import com.ptit.core_platform_service.repository.JDRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse;

import java.time.LocalDateTime;
import java.util.List;

class CVDiagnosisServiceImplTest {

    private CVDiagnosisRepository diagnosisRepository;
    private CVDiagnosisServiceImpl diagnosisService;

    private UUID diagnosisId;
    private CVDiagnosis diagnosis;

    @BeforeEach
    void setUp() {

        diagnosisRepository = mock(CVDiagnosisRepository.class);

        diagnosisService = new CVDiagnosisServiceImpl(
                diagnosisRepository,
                mock(CVRepository.class),
                mock(JDRepository.class),
                mock(ApplicationEventPublisher.class),
                new ObjectMapper());

        diagnosisId = UUID.randomUUID();

        diagnosis = CVDiagnosis.builder()
                .diagnosisId(diagnosisId)
                .status(CVDiagnosisStatus.PROCESSING)
                .build();

        when(diagnosisRepository.findById(diagnosisId))
                .thenReturn(Optional.of(diagnosis));
    }

    /**
     * Báo cáo hợp lệ được lưu thành công.
     */
    @Test
    void shouldSaveValidAuditReport() {

        String auditReport = createValidAuditReport();

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        auditReport,
                        true,
                        null));

        assertEquals(
                CVDiagnosisStatus.COMPLETED,
                diagnosis.getStatus());

        assertEquals(
                auditReport,
                diagnosis.getAuditReport());

        assertNull(diagnosis.getErrorMessage());

        assertNotNull(diagnosis.getCompletedAt());

        verify(diagnosisRepository).save(diagnosis);
    }

    /**
     * Báo cáo rỗng phải dẫn đến FAILED.
     */
    @Test
    void shouldRejectEmptyAuditReport() {

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        "   ",
                        true,
                        null));

        assertFailedDiagnosis();
    }

    /**
     * JSON sai cú pháp phải bị từ chối.
     */
    @Test
    void shouldRejectMalformedAuditReport() {

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        "{\"summary\":",
                        true,
                        null));

        assertFailedDiagnosis();
    }

    /**
     * JSON object rỗng không phải báo cáo hợp lệ.
     */
    @Test
    void shouldRejectEmptyJsonObject() {

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        "{}",
                        true,
                        null));

        assertFailedDiagnosis();
    }

    /**
     * JSON array không phải báo cáo hợp lệ.
     */
    @Test
    void shouldRejectJsonArray() {

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        "[]",
                        true,
                        null));

        assertFailedDiagnosis();
    }

    /**
     * Xử lý thông báo thất bại từ AI Engine.
     */
    @Test
    void shouldMarkDiagnosisFailedWhenAiReportsFailure() {

        diagnosisService.handleDiagnosisFailed(
                diagnosisId,
                "Invalid STAR response");

        assertFailedDiagnosis();

        assertEquals(
                "Invalid STAR response",
                diagnosis.getErrorMessage());
    }

    /**
     * Không ghi đè kết quả đã hoàn thành
     * khi nhận thông báo lỗi đến sau.
     */
    @Test
    void shouldNotOverwriteCompletedDiagnosis() {

        String auditReport = createValidAuditReport();

        diagnosis.setStatus(
                CVDiagnosisStatus.COMPLETED);

        diagnosis.setAuditReport(auditReport);

        diagnosisService.handleDiagnosisFailed(
                diagnosisId,
                "Late failure message");

        assertEquals(
                CVDiagnosisStatus.COMPLETED,
                diagnosis.getStatus());

        assertEquals(
                auditReport,
                diagnosis.getAuditReport());

        assertNull(diagnosis.getErrorMessage());

        verify(diagnosisRepository, never())
                .save(any(CVDiagnosis.class));
    }

    /**
     * Không ghi đè FAILED bằng kết quả đến sau.
     */
    @Test
    void shouldNotOverwriteFailedDiagnosis() {

        diagnosis.setStatus(
                CVDiagnosisStatus.FAILED);

        diagnosis.setErrorMessage(
                "Previous failure");

        diagnosisService.handleDiagnosisCompleted(
                new CVDiagnosisResult(
                        diagnosisId,
                        createValidAuditReport(),
                        true,
                        null));

        assertEquals(
                CVDiagnosisStatus.FAILED,
                diagnosis.getStatus());

        assertEquals(
                "Previous failure",
                diagnosis.getErrorMessage());

        assertNull(diagnosis.getAuditReport());

        verify(diagnosisRepository, never())
                .save(any(CVDiagnosis.class));
    }

    /**
     * Lỗi lưu Database phải được truyền ra ngoài,
     * không được nuốt exception.
     */
    @Test
    void shouldPropagateDatabaseSaveFailure() {

        when(diagnosisRepository.save(diagnosis))
                .thenThrow(new IllegalStateException(
                        "Database save failed"));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> diagnosisService.handleDiagnosisCompleted(
                        new CVDiagnosisResult(
                                diagnosisId,
                                createValidAuditReport(),
                                true,
                                null)));

        assertEquals(
                "Database save failed",
                exception.getMessage());
    }

    /**
     * Lấy đúng danh sách lịch sử của sinh viên.
     */
    @Test
    void shouldReturnDiagnosisHistoryForStudent() {

        String studentId = "TEST_STUDENT_01";

        LocalDateTime now = LocalDateTime.now();

        CVDiagnosisHistoryResponse latest = new CVDiagnosisHistoryResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Backend Java Intern",
                CVDiagnosisStatus.COMPLETED,
                now,
                now.plusSeconds(5));

        CVDiagnosisHistoryResponse older = new CVDiagnosisHistoryResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Frontend Intern",
                CVDiagnosisStatus.FAILED,
                now.minusDays(1),
                now.minusDays(1).plusSeconds(5));

        when(diagnosisRepository.findHistoryByStudentId(studentId))
                .thenReturn(List.of(latest, older));

        var history = diagnosisService.getDiagnosisHistory(studentId);

        assertEquals(2, history.size());

        assertEquals(
                latest.diagnosisId(),
                history.get(0).diagnosisId());

        assertEquals(
                "Backend Java Intern",
                history.get(0).jdTitle());

        assertEquals(
                CVDiagnosisStatus.COMPLETED,
                history.get(0).status());

        assertEquals(
                older.diagnosisId(),
                history.get(1).diagnosisId());

        assertEquals(
                CVDiagnosisStatus.FAILED,
                history.get(1).status());

        verify(diagnosisRepository)
                .findHistoryByStudentId(studentId);
    }

    /**
     * Sinh viên chưa có lịch sử phải nhận danh sách rỗng.
     */
    @Test
    void shouldReturnEmptyHistoryWhenStudentHasNoDiagnosis() {

        String studentId = "TEST_STUDENT_02";

        when(diagnosisRepository.findHistoryByStudentId(studentId))
                .thenReturn(List.of());

        var history = diagnosisService.getDiagnosisHistory(studentId);

        assertNotNull(history);

        assertTrue(history.isEmpty());

        verify(diagnosisRepository)
                .findHistoryByStudentId(studentId);
    }

    /**
     * Từ chối studentId null.
     */
    @Test
    void shouldRejectNullStudentIdForHistory() {

        assertThrows(
                IllegalArgumentException.class,
                () -> diagnosisService.getDiagnosisHistory(null));

        verify(diagnosisRepository, never())
                .findHistoryByStudentId(anyString());
    }

    /**
     * Từ chối studentId rỗng.
     */
    @Test
    void shouldRejectBlankStudentIdForHistory() {

        assertThrows(
                IllegalArgumentException.class,
                () -> diagnosisService.getDiagnosisHistory("   "));

        verify(diagnosisRepository, never())
                .findHistoryByStudentId(anyString());
    }

    private void assertFailedDiagnosis() {

        assertEquals(
                CVDiagnosisStatus.FAILED,
                diagnosis.getStatus());

        assertNull(diagnosis.getAuditReport());

        assertNotNull(diagnosis.getErrorMessage());

        assertFalse(
                diagnosis.getErrorMessage().isBlank());

        assertNotNull(diagnosis.getCompletedAt());

        verify(diagnosisRepository).save(diagnosis);
    }

    private String createValidAuditReport() {

        return """
                {
                    "summary": {
                        "totalKeywords": 1,
                        "matchedKeywords": 1,
                        "missingKeywords": 0,
                        "unclearKeywords": 1,
                        "keywordCoveragePercent": 100.0,
                        "layoutScorePercent": 20.0,
                        "starStatus": "INSUFFICIENT_DATA",
                        "projectRelatedEntries": 0,
                        "recommendationCount": 1
                    },
                    "keywordAnalysis": {
                        "totalKeywords": 1,
                        "matchedKeywords": ["Java"],
                        "missingKeywords": [],
                        "unclearKeywords": ["Java"],
                        "coveragePercent": 100.0,
                        "hasJdKeywords": true
                    },
                    "layoutAnalysis": {
                        "totalSections": 5,
                        "presentSections": 1,
                        "scorePercent": 20.0,
                        "sections": [
                            {"sectionName": "Summary", "present": false},
                            {"sectionName": "Skills", "present": true},
                            {"sectionName": "Experience", "present": false},
                            {"sectionName": "Projects", "present": false},
                            {"sectionName": "Education", "present": false}
                        ],
                        "missingSections": [
                            "Summary",
                            "Experience",
                            "Projects",
                            "Education"
                        ]
                    },
                    "starAnalysis": {
                        "status": "INSUFFICIENT_DATA",
                        "totalEntriesAnalyzed": 0,
                        "projectRelatedEntries": 0,
                        "nonProjectEntries": 0,
                        "entries": [],
                        "message": "Không đủ dữ liệu STAR."
                    },
                    "recommendations": [
                        {
                            "category": "KEYWORD_UNCLEAR",
                            "item": "Java",
                            "message": "Bổ sung minh chứng thực tế nếu có."
                        }
                    ]
                }
                """;
    }
}