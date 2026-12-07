
package com.ptit.core_platform_service.service;

import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisResponse;
import com.ptit.core_platform_service.dto.diagnosis.CreateCVDiagnosisRequest;
import com.ptit.core_platform_service.messaging.CVDiagnosisResult;
import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse;
import java.util.List;
import java.util.UUID;

public interface CVDiagnosisService {

        /**
         * Tạo yêu cầu CV Diagnosis.
         */
        CVDiagnosisResponse createDiagnosis(
                        String studentId,
                        CreateCVDiagnosisRequest request);

        /**
         * Lấy chi tiết kết quả CV Diagnosis.
         */
        CVDiagnosisResponse getDiagnosis(
                        String studentId,
                        UUID diagnosisId);

        /**
         * Lấy lịch sử CV Diagnosis của sinh viên.
         */
        List<CVDiagnosisHistoryResponse> getDiagnosisHistory(
                        String studentId);

        /**
         * Xử lý kết quả CV Diagnosis từ AI Engine.
         */
        void handleDiagnosisCompleted(
                        CVDiagnosisResult result);

        /**
         * Cập nhật trạng thái khi yêu cầu đã được gửi đến RabbitMQ.
         */
        void markDiagnosisProcessing(UUID diagnosisId);

        /**
         * Xử lý khi gửi yêu cầu CV Diagnosis sang RabbitMQ thất bại.
         */
        void handleDiagnosisDispatchFailed(
                        UUID diagnosisId,
                        String errorMessage);

        void handleDiagnosisFailed(UUID diagnosisId, String errorMessage);

}
