package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.dto.diagnosis.CreateCVDiagnosisRequest;

import com.ptit.core_platform_service.entity.CV;
import com.ptit.core_platform_service.entity.JD;
import com.ptit.core_platform_service.entity.CVDiagnosis;
import com.ptit.core_platform_service.entity.enums.ProcessingStatus;

import com.ptit.core_platform_service.repository.CVRepository;
import com.ptit.core_platform_service.repository.JDRepository;
import com.ptit.core_platform_service.repository.CVDiagnosisRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CVDiagnosisInputValidationTest {

    private static final String STUDENT_ID = "TEST_STUDENT_01";

    private CVRepository cvRepository;
    private JDRepository jdRepository;
    private CVDiagnosisRepository diagnosisRepository;

    private ApplicationEventPublisher eventPublisher;

    private CVDiagnosisServiceImpl diagnosisService;

    private UUID cvId;
    private UUID jdId;

    private CV cv;
    private JD jd;

    @BeforeEach
    void setUp() {

        cvRepository = mock(CVRepository.class);

        jdRepository = mock(JDRepository.class);

        diagnosisRepository = mock(CVDiagnosisRepository.class);

        eventPublisher = mock(ApplicationEventPublisher.class);

        diagnosisService = new CVDiagnosisServiceImpl(
                diagnosisRepository,
                cvRepository,
                jdRepository,
                eventPublisher,
                new ObjectMapper());

        cvId = UUID.randomUUID();
        jdId = UUID.randomUUID();

        cv = mock(CV.class, RETURNS_DEEP_STUBS);

        jd = mock(JD.class, RETURNS_DEEP_STUBS);

        when(cv.getStudent().getStudentId())
                .thenReturn(STUDENT_ID);

        when(jd.getStudent().getStudentId())
                .thenReturn(STUDENT_ID);

        when(cv.getStatus())
                .thenReturn(ProcessingStatus.COMPLETED);

        when(jd.getStatus())
                .thenReturn(ProcessingStatus.COMPLETED);

        when(cv.getStructuredContent())
                .thenReturn("{}");

        when(jd.getStructuredContent())
                .thenReturn("{\"skills\":[]}");

        when(cvRepository.findById(cvId))
                .thenReturn(Optional.of(cv));

        when(jdRepository.findById(jdId))
                .thenReturn(Optional.of(jd));
    }

    /**
     * Từ chối khi CV chưa hoàn thành Preprocessing.
     */
    @Test
    void shouldRejectCvWhenPreprocessingIsNotCompleted() {

        for (ProcessingStatus status : ProcessingStatus.values()) {

            if (status == ProcessingStatus.COMPLETED) {
                continue;
            }

            when(cv.getStatus()).thenReturn(status);

            assertCreateRejected(
                    HttpStatus.CONFLICT,
                    "CV has not completed preprocessing.");
        }
    }

    /**
     * Từ chối khi JD chưa hoàn thành Preprocessing.
     */
    @Test
    void shouldRejectJdWhenPreprocessingIsNotCompleted() {

        for (ProcessingStatus status : ProcessingStatus.values()) {

            if (status == ProcessingStatus.COMPLETED) {
                continue;
            }

            when(jd.getStatus()).thenReturn(status);

            assertCreateRejected(
                    HttpStatus.CONFLICT,
                    "JD has not completed preprocessing.");
        }
    }

    /**
     * Từ chối khi CV không tồn tại.
     */
    @Test
    void shouldRejectNonExistingCv() {

        when(cvRepository.findById(cvId))
                .thenReturn(Optional.empty());

        assertCreateRejected(
                HttpStatus.NOT_FOUND,
                "CV not found.");
    }

    /**
     * Từ chối CV thuộc sinh viên khác.
     */
    @Test
    void shouldRejectCvOwnedByAnotherStudent() {

        when(cv.getStudent().getStudentId())
                .thenReturn("TEST_STUDENT_02");

        assertCreateRejected(
                HttpStatus.NOT_FOUND,
                "CV not found.");
    }

    /**
     * Không trả về báo cáo nếu JD thuộc sinh viên khác.
     */
    @Test
    void shouldRejectDiagnosisWhenJdBelongsToAnotherStudent() {

        UUID diagnosisId = UUID.randomUUID();

        when(jd.getStudent().getStudentId())
                .thenReturn("TEST_STUDENT_02");

        CVDiagnosis diagnosis = CVDiagnosis.builder()
                .diagnosisId(diagnosisId)
                .cv(cv)
                .jd(jd)
                .build();

        when(diagnosisRepository.findById(diagnosisId))
                .thenReturn(Optional.of(diagnosis));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.getDiagnosis(
                        STUDENT_ID,
                        diagnosisId));

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode());

        assertEquals(
                "CV Diagnosis not found.",
                exception.getReason());

        verify(diagnosisRepository, never())
                .save(any(CVDiagnosis.class));

        verifyNoInteractions(eventPublisher);
    }

    /**
     * Kiểm tra lỗi nghiệp vụ và xác nhận hệ thống
     * không lưu Diagnosis hoặc phát sự kiện.
     */
    private void assertCreateRejected(
            HttpStatus expectedStatus,
            String expectedMessage) {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> diagnosisService.createDiagnosis(
                        STUDENT_ID,
                        new CreateCVDiagnosisRequest(cvId, jdId)));

        assertEquals(
                expectedStatus,
                exception.getStatusCode());

        assertEquals(
                expectedMessage,
                exception.getReason());

        verifyNoInteractions(
                diagnosisRepository,
                eventPublisher);
    }
}