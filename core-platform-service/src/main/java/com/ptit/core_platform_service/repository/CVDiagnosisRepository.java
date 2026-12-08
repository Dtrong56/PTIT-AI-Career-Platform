package com.ptit.core_platform_service.repository;

import com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse;
import com.ptit.core_platform_service.entity.CVDiagnosis;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CVDiagnosisRepository
                extends JpaRepository<CVDiagnosis, UUID> {

        /**
         * Lấy lịch sử CV Diagnosis thuộc sinh viên.
         * Chỉ lấy các trường cần thiết cho danh sách lịch sử.
         */
        @Query("""
                        SELECT new com.ptit.core_platform_service.dto.diagnosis.CVDiagnosisHistoryResponse(
                            d.diagnosisId,
                            cv.cvId,
                            jd.jdId,
                            jd.title,
                            d.status,
                            d.createdAt,
                            d.completedAt
                        )
                        FROM CVDiagnosis d
                        JOIN d.cv cv
                        JOIN d.jd jd
                        WHERE cv.student.studentId = :studentId
                          AND jd.student.studentId = :studentId
                        ORDER BY d.createdAt DESC, d.diagnosisId DESC
                        """)
        List<CVDiagnosisHistoryResponse> findHistoryByStudentId(
                        @Param("studentId") String studentId);
}