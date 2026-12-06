
package com.ptit.core_platform_service.controller;

import com.ptit.core_platform_service.config.security.CurrentUser;
import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisResponse;
import com.ptit.core_platform_service.dto.diagnosis.CreateCVDiagnosisRequest;
import com.ptit.core_platform_service.service.CVDiagnosisService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
@RequestMapping("/api/core/cv-diagnoses")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('STUDENT')")
public class CVDiagnosisController {

    private final CVDiagnosisService cvDiagnosisService;

    /**
     * POST /api/core/cv-diagnoses
     *
     * Tạo yêu cầu chẩn đoán CV.
     */
    @PostMapping
    public CVDiagnosisResponse createDiagnosis(
            @Valid @RequestBody CreateCVDiagnosisRequest request) {

        String studentId = CurrentUser.getStudentId();

        if (studentId == null || studentId.isBlank()) {
            throw new IllegalStateException(
                    "Student ID not found in JWT.");
        }

        return cvDiagnosisService.createDiagnosis(
                studentId,
                request);
    }

    /**
     * GET /api/core/cv-diagnoses
     *
     * Lấy lịch sử CV Diagnosis của sinh viên
     * đang đăng nhập.
     */
    @GetMapping
    public List<CVDiagnosisHistoryResponse> getDiagnosisHistory() {

        String studentId = CurrentUser.getStudentId();

        if (studentId == null || studentId.isBlank()) {

            throw new IllegalStateException(
                    "Student ID not found in JWT.");
        }

        return cvDiagnosisService.getDiagnosisHistory(studentId);
    }

    /**
     * GET /api/core/cv-diagnoses/{diagnosisId}
     *
     * Lấy trạng thái và CV Audit Report.
     */
    @GetMapping("/{diagnosisId}")
    public CVDiagnosisResponse getDiagnosis(
            @PathVariable UUID diagnosisId) {

        String studentId = CurrentUser.getStudentId();

        if (studentId == null || studentId.isBlank()) {
            throw new IllegalStateException(
                    "Student ID not found in JWT.");
        }

        return cvDiagnosisService.getDiagnosis(
                studentId,
                diagnosisId);
    }

    /**
     * Xử lý lỗi nghiệp vụ trong module CV Diagnosis.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleDiagnosisException(
            ResponseStatusException exception) {

        String message = exception.getReason();

        if (message == null || message.isBlank()) {
            message = "CV Diagnosis request failed.";
        }

        Map<String, Object> response = Map.of(
                "status", exception.getStatusCode().value(),
                "message", message);

        return ResponseEntity
                .status(exception.getStatusCode())
                .body(response);
    }
}