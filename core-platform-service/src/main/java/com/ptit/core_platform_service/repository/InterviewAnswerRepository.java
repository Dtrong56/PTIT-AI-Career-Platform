package com.ptit.core_platform_service.repository;

import com.ptit.core_platform_service.entity.InterviewAnswer;
import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewAnswerRepository extends JpaRepository<InterviewAnswer, UUID> {

        Optional<InterviewAnswer> findByQuestion_QuestionId(UUID questionId);

        List<InterviewAnswer> findByQuestion_Session_SessionId(UUID sessionId);

        // Đếm câu trả lời đang xử lý của một phiên (SD 4.4.4.6b)
        long countByQuestion_Session_SessionIdAndStatusIn(
                        UUID sessionId,
                        Collection<AnswerStatus> statuses);
}
