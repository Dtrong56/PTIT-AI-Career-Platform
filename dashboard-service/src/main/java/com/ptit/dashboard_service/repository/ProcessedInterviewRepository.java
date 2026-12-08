package com.ptit.dashboard_service.repository;

import com.ptit.dashboard_service.entity.ProcessedInterview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedInterviewRepository
        extends JpaRepository<ProcessedInterview, UUID> {
}
