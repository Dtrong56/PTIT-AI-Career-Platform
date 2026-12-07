
package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisResponse;
import com.ptit.core_platform_service.dto.diagnosis.CreateCVDiagnosisRequest;

import com.ptit.core_platform_service.entity.CV;
import com.ptit.core_platform_service.entity.JD;
import com.ptit.core_platform_service.entity.CVDiagnosis;

import com.ptit.core_platform_service.entity.enums.CVDiagnosisStatus;
import com.ptit.core_platform_service.entity.enums.ProcessingStatus;

import com.ptit.core_platform_service.messaging.CVDiagnosisRequest;
import com.ptit.core_platform_service.messaging.CVDiagnosisResult;

import com.ptit.core_platform_service.repository.CVRepository;
import com.ptit.core_platform_service.repository.JDRepository;
import com.ptit.core_platform_service.repository.CVDiagnosisRepository;

import com.ptit.core_platform_service.service.CVDiagnosisService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import com.ptit.core_platform_service.messaging.event.CVDiagnosisRequestedEvent;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Propagation;
import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CVDiagnosisServiceImpl implements CVDiagnosisService {

        private final CVDiagnosisRepository diagnosisRepository;
        private final CVRepository cvRepository;
        private final JDRepository jdRepository;

        private final ApplicationEventPublisher eventPublisher;

        private final ObjectMapper objectMapper;

        /**
         * Tạo yêu cầu CV Diagnosis.
         *
         * Flow:
         * 1. Validate studentId.
         * 2. Tìm CV và JD.
         * 3. Kiểm tra quyền sở hữu.
         * 4. Kiểm tra preprocessing COMPLETED.
         * 5. Lấy structuredContent.
         * 6. Tạo CVDiagnosis với trạng thái PENDING.
         * 7. Lưu database.
         * 8. Gửi CV_DIAGNOSIS_REQUEST sang AI Engine.
         */
        @Override
        @Transactional
        public CVDiagnosisResponse createDiagnosis(
                        String studentId,
                        CreateCVDiagnosisRequest request) {

                // 1. Validate input
                if (studentId == null || studentId.isBlank()) {
                        throw new IllegalArgumentException(
                                        "studentId must not be empty.");
                }

                if (request == null
                                || request.cvId() == null
                                || request.jdId() == null) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "CV ID and JD ID must not be null.");
                }

                // 2. Find CV
                CV cv = cvRepository.findById(request.cvId())
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "CV not found."));

                // 3. Check CV ownership
                if (!Objects.equals(
                                cv.getStudent().getStudentId(),
                                studentId)) {

                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "CV not found.");
                }

                // 4. Find JD and check ownership
                JD jd = jdRepository.findById(request.jdId())
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "JD not found."));

                if (!Objects.equals(
                                jd.getStudent().getStudentId(),
                                studentId)) {

                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "JD not found.");
                }

                // 5. Check preprocessing status
                if (cv.getStatus() != ProcessingStatus.COMPLETED) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "CV has not completed preprocessing.");
                }

                if (jd.getStatus() != ProcessingStatus.COMPLETED) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "JD has not completed preprocessing.");
                }

                // 6. Check structured content
                if (cv.getStructuredContent() == null
                                || cv.getStructuredContent().isBlank()) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "CV structured content is empty.");
                }

                if (jd.getStructuredContent() == null
                                || jd.getStructuredContent().isBlank()) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "JD structured content is empty.");
                }

                // 7. Create diagnosis
                CVDiagnosis diagnosis = CVDiagnosis.builder()
                                .cv(cv)
                                .jd(jd)
                                .status(CVDiagnosisStatus.PENDING)
                                .createdAt(LocalDateTime.now())
                                .build();

                // 8. Save diagnosis
                diagnosis = diagnosisRepository.save(diagnosis);

                // 9. Create RabbitMQ request
                CVDiagnosisRequest diagnosisRequest = new CVDiagnosisRequest(
                                diagnosis.getDiagnosisId(),
                                cv.getCvId(),
                                jd.getJdId(),
                                cv.getStructuredContent(),
                                jd.getStructuredContent());

                // 10. Publish event.
                // RabbitMQ request will be sent after transaction commit.
                eventPublisher.publishEvent(
                                new CVDiagnosisRequestedEvent(diagnosisRequest));

                // 11. Return PENDING response
                return toResponse(diagnosis);
        }

        /**
         * Lấy chi tiết CV Diagnosis.
         */
        @Override
        @Transactional(readOnly = true)
        public CVDiagnosisResponse getDiagnosis(
                        String studentId,
                        UUID diagnosisId) {

                CVDiagnosis diagnosis = diagnosisRepository
                                .findById(diagnosisId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "CV Diagnosis not found."));

                // Kiểm tra quyền sở hữu CV.
                boolean ownsCv = Objects.equals(
                                diagnosis.getCv().getStudent().getStudentId(),
                                studentId);

                // Kiểm tra quyền sở hữu JD.
                boolean ownsJd = Objects.equals(
                                diagnosis.getJd().getStudent().getStudentId(),
                                studentId);

                if (!ownsCv || !ownsJd) {

                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "CV Diagnosis not found.");
                }

                return toResponse(diagnosis);
        }

        /**
         * Lấy lịch sử CV Diagnosis của sinh viên.
         */
        @Override
        @Transactional(readOnly = true)
        public List<CVDiagnosisHistoryResponse> getDiagnosisHistory(
                        String studentId) {

                if (studentId == null || studentId.isBlank()) {

                        throw new IllegalArgumentException(
                                        "studentId must not be empty.");
                }

                return diagnosisRepository.findHistoryByStudentId(
                                studentId);
        }

        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void markDiagnosisProcessing(UUID diagnosisId) {

                if (diagnosisId == null) {
                        throw new IllegalArgumentException(
                                        "Diagnosis ID must not be null.");
                }

                CVDiagnosis diagnosis = diagnosisRepository
                                .findById(diagnosisId)
                                .orElseThrow(() -> new RuntimeException(
                                                "CV Diagnosis not found: " + diagnosisId));

                // Không ghi đè trạng thái đã hoàn thành hoặc thất bại.
                if (diagnosis.getStatus() != CVDiagnosisStatus.PENDING) {
                        return;
                }

                diagnosis.setStatus(CVDiagnosisStatus.PROCESSING);

                diagnosisRepository.save(diagnosis);
        }

        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void handleDiagnosisDispatchFailed(
                        UUID diagnosisId,
                        String errorMessage) {

                if (diagnosisId == null) {
                        throw new IllegalArgumentException(
                                        "Diagnosis ID must not be null.");
                }

                CVDiagnosis diagnosis = diagnosisRepository
                                .findById(diagnosisId)
                                .orElseThrow(() -> new RuntimeException(
                                                "CV Diagnosis not found: " + diagnosisId));

                // Không ghi đè kết quả cuối cùng.
                if (diagnosis.getStatus() == CVDiagnosisStatus.COMPLETED
                                || diagnosis.getStatus() == CVDiagnosisStatus.FAILED) {
                        return;
                }

                diagnosis.setStatus(CVDiagnosisStatus.FAILED);

                diagnosis.setErrorMessage(
                                errorMessage == null || errorMessage.isBlank()
                                                ? "Failed to publish CV Diagnosis request to RabbitMQ."
                                                : errorMessage);

                diagnosis.setCompletedAt(LocalDateTime.now());

                diagnosisRepository.save(diagnosis);
        }

        @Override
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void handleDiagnosisFailed(UUID diagnosisId, String errorMessage) {
                if (diagnosisId == null) {
                        throw new IllegalArgumentException("Diagnosis ID must not be null.");
                }

                CVDiagnosis diagnosis = diagnosisRepository
                                .findById(diagnosisId)
                                .orElseThrow(() -> new RuntimeException(
                                                "CV Diagnosis not found: " + diagnosisId));

                if (diagnosis.getStatus() == CVDiagnosisStatus.COMPLETED
                                || diagnosis.getStatus() == CVDiagnosisStatus.FAILED) {
                        return;
                }

                diagnosis.setStatus(CVDiagnosisStatus.FAILED);
                diagnosis.setErrorMessage(
                                errorMessage == null || errorMessage.isBlank()
                                                ? "CV Diagnosis processing failed in AI Engine."
                                                : errorMessage);
                diagnosis.setCompletedAt(LocalDateTime.now());

                diagnosisRepository.save(diagnosis);
        }

        /**
         * Xử lý kết quả từ AI Engine.
         *
         * Flow:
         * 1. Tìm CVDiagnosis theo diagnosisId.
         * 2. Kiểm tra kết quả từ AI Engine.
         * 3. Nếu thất bại: cập nhật FAILED.
         * 4. Nếu thành công: lưu auditReport.
         * 5. Cập nhật COMPLETED.
         * 6. Lưu database.
         */

        @Override
        @Transactional
        public void handleDiagnosisCompleted(
                        CVDiagnosisResult result) {

                if (result == null || result.diagnosisId() == null) {
                        throw new IllegalArgumentException(
                                        "Diagnosis result and diagnosisId must not be null.");
                }

                // 1. Find diagnosis
                CVDiagnosis diagnosis = diagnosisRepository
                                .findById(result.diagnosisId())
                                .orElseThrow(() -> new RuntimeException(
                                                "CV Diagnosis not found: "
                                                                + result.diagnosisId()));

                // 2. Avoid overwriting an already completed result
                if (diagnosis.getStatus() == CVDiagnosisStatus.COMPLETED
                                || diagnosis.getStatus() == CVDiagnosisStatus.FAILED) {
                        return;
                }

                // 3. Handle failed result
                if (!result.success()) {

                        diagnosis.setStatus(CVDiagnosisStatus.FAILED);

                        diagnosis.setErrorMessage(
                                        result.errorMessage() == null
                                                        || result.errorMessage().isBlank()
                                                                        ? "CV Diagnosis processing failed."
                                                                        : result.errorMessage());

                } else {

                        // 4. Validate audit report
                        if (result.auditReport() == null
                                        || result.auditReport().isBlank()) {

                                diagnosis.setStatus(CVDiagnosisStatus.FAILED);

                                diagnosis.setErrorMessage(
                                                "AI Engine returned an empty audit report.");

                        } else {

                                try {
                                        JsonNode auditReport = objectMapper.readTree(
                                                        result.auditReport());

                                        validateAuditReport(auditReport);

                                        diagnosis.setAuditReport(
                                                        result.auditReport());

                                        diagnosis.setStatus(
                                                        CVDiagnosisStatus.COMPLETED);

                                        diagnosis.setErrorMessage(null);

                                } catch (Exception exception) {

                                        diagnosis.setAuditReport(null);

                                        diagnosis.setStatus(
                                                        CVDiagnosisStatus.FAILED);

                                        diagnosis.setErrorMessage(
                                                        "AI Engine returned an invalid CV audit report.");
                                }
                        }
                }

                // 5. Update completion time
                diagnosis.setCompletedAt(LocalDateTime.now());

                // 6. Save
                diagnosisRepository.save(diagnosis);
        }

        /**
         * Kiểm tra cấu trúc CV Audit Report
         * trước khi lưu kết quả vào Database.
         */
        private void validateAuditReport(JsonNode report) {

                if (report == null || !report.isObject()) {
                        throw new IllegalArgumentException(
                                        "Audit report must be a JSON object.");
                }

                // Kiểm tra năm thành phần chính.
                if (!report.path("summary").isObject()
                                || !report.path("keywordAnalysis").isObject()
                                || !report.path("layoutAnalysis").isObject()
                                || !report.path("starAnalysis").isObject()
                                || !report.path("recommendations").isArray()) {

                        throw new IllegalArgumentException(
                                        "Invalid audit report structure.");
                }

                JsonNode summary = report.path("summary");
                JsonNode keyword = report.path("keywordAnalysis");
                JsonNode layout = report.path("layoutAnalysis");
                JsonNode star = report.path("starAnalysis");

                // Kiểm tra dữ liệu tổng quan.
                if (!summary.path("totalKeywords").isIntegralNumber()
                                || !summary.path("recommendationCount")
                                                .isIntegralNumber()) {

                        throw new IllegalArgumentException(
                                        "Invalid audit report summary.");
                }

                // Kiểm tra Keyword Analysis.
                if (!keyword.path("totalKeywords").isIntegralNumber()
                                || !keyword.path("matchedKeywords").isArray()
                                || !keyword.path("missingKeywords").isArray()
                                || !keyword.path("hasJdKeywords").isBoolean()) {

                        throw new IllegalArgumentException(
                                        "Invalid keyword analysis.");
                }

                // Kiểm tra Readability & Layout.
                if (!layout.path("scorePercent").isNumber()
                                || !layout.path("sections").isArray()
                                || !layout.path("missingSections").isArray()) {

                        throw new IllegalArgumentException(
                                        "Invalid layout analysis.");
                }

                // Kiểm tra trạng thái STAR.
                String starStatus = star.path("status").asText("");

                if (!"COMPLETED".equals(starStatus)
                                && !"INSUFFICIENT_DATA".equals(starStatus)) {

                        throw new IllegalArgumentException(
                                        "Invalid STAR analysis status.");
                }

                if (!star.path("entries").isArray()) {

                        throw new IllegalArgumentException(
                                        "Invalid STAR analysis entries.");
                }

                // Kiểm tra các đề xuất cải thiện.
                for (JsonNode recommendation : report.path("recommendations")) {

                        if (!recommendation.path("category").isTextual()
                                        || recommendation.path("category")
                                                        .asText().isBlank()
                                        || !recommendation.path("message").isTextual()
                                        || recommendation.path("message")
                                                        .asText().isBlank()) {

                                throw new IllegalArgumentException(
                                                "Invalid audit report recommendation.");
                        }
                }
        }

        /**
         * Mapping Entity -> Response.
         */
        private CVDiagnosisResponse toResponse(
                        CVDiagnosis diagnosis) {

                JsonNode auditReport = null;

                if (diagnosis.getAuditReport() != null
                                && !diagnosis.getAuditReport().isBlank()) {

                        try {
                                auditReport = objectMapper.readTree(
                                                diagnosis.getAuditReport());

                        } catch (Exception exception) {

                                throw new IllegalStateException(
                                                "Stored audit report is invalid JSON.",
                                                exception);
                        }
                }

                return new CVDiagnosisResponse(
                                diagnosis.getDiagnosisId(),
                                diagnosis.getCv().getCvId(),
                                diagnosis.getJd().getJdId(),
                                diagnosis.getStatus(),
                                auditReport,
                                diagnosis.getErrorMessage(),
                                diagnosis.getCreatedAt(),
                                diagnosis.getCompletedAt());
        }
}
