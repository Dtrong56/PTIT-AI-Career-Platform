package com.ptit.core_platform_service.repository;

import com.ptit.core_platform_service.entity.InterviewQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InterviewQuestionRepository extends JpaRepository<InterviewQuestion, UUID> {

        List<InterviewQuestion> findBySession_SessionIdOrderByOrderIndexAsc(UUID sessionId);
}
