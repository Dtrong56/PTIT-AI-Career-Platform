package com.ptit.core_platform_service.controller;

import com.ptit.core_platform_service.config.security.CurrentUser;
import com.ptit.core_platform_service.dto.interview.ConfirmAnswerRequest;
import com.ptit.core_platform_service.dto.interview.InterviewAnswerResponse;
import com.ptit.core_platform_service.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/core/answers")
@RequiredArgsConstructor
public class InterviewAnswerController {

    private final InterviewService interviewService;

    /**
     * GET /api/core/answers/{answerId}
     *
     * Trạng thái câu trả lời + văn bản nhận dạng (SD 4.4.4.4a).
     *
     * TRANSCRIBING
     * STT_FAILED
     * WAITING_CONFIRM
     * SUBMITTED
     * EVALUATED
     * EVALUATION_FAILED
     * SKIPPED
     */
    @GetMapping("/{answerId}")
    public InterviewAnswerResponse getAnswer(
            @PathVariable UUID answerId) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.getAnswer(studentId, answerId);
    }

    /**
     * PUT /api/core/answers/{answerId}/confirm
     *
     * Sinh viên xác nhận văn bản nhận dạng
     * -> INTERVIEW_EVALUATION_REQUEST -> RabbitMQ -> AI Engine
     */
    @PutMapping("/{answerId}/confirm")
    public InterviewAnswerResponse confirmAnswer(
            @PathVariable UUID answerId,
            @RequestBody ConfirmAnswerRequest request) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.confirmAnswer(studentId, answerId, request);
    }
}
