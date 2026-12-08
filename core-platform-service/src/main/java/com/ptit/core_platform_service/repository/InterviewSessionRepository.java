package com.ptit.core_platform_service.repository;

import com.ptit.core_platform_service.entity.InterviewSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewSessionRepository extends JpaRepository<InterviewSession, UUID> {

        @Query("""
                        SELECT s
                        FROM InterviewSession s
                        JOIN s.analysis a
                        JOIN a.cv cv
                        JOIN cv.student student
                        WHERE student.studentId = :studentId
                        ORDER BY s.createdAt DESC
                        """)
        List<InterviewSession> findByStudentId(
                        @Param("studentId") String studentId);

        /**
         * Khóa phiên khi kết thúc phỏng vấn hoặc nhận kết quả chấm,
         * để hai luồng không cùng bỏ lỡ việc gửi INTERVIEW_REPORT_REQUEST.
         */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT s FROM InterviewSession s WHERE s.sessionId = :sessionId")
        Optional<InterviewSession> findByIdForUpdate(
                        @Param("sessionId") UUID sessionId);
}
