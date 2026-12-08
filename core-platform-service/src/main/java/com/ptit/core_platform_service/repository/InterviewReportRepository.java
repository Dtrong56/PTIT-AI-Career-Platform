package com.ptit.core_platform_service.repository;

import com.ptit.core_platform_service.entity.InterviewReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InterviewReportRepository extends JpaRepository<InterviewReport, UUID> {

        Optional<InterviewReport> findBySession_SessionId(UUID sessionId);
}
