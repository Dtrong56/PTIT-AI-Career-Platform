package com.ptit.core_platform_service.controller;

import com.ptit.core_platform_service.config.security.CurrentUser;
import com.ptit.core_platform_service.dto.interview.CreateInterviewRequest;
import com.ptit.core_platform_service.dto.interview.InterviewAnswerResponse;
import com.ptit.core_platform_service.dto.interview.InterviewReportResponse;
import com.ptit.core_platform_service.dto.interview.InterviewSessionResponse;
import com.ptit.core_platform_service.dto.interview.SubmitAnswerRequest;
import com.ptit.core_platform_service.service.InterviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/core/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    /**
     * POST /api/core/interviews
     *
     * Flow:
     * Frontend
     * -> API Gateway
     * -> InterviewController
     * -> InterviewService
     * -> Kiểm tra Analysis COMPLETED
     * -> Tạo phiên PREPARING
     * -> INTERVIEW_QUESTION_REQUEST -> RabbitMQ -> AI Engine
     */
    @PostMapping
    public InterviewSessionResponse createInterview(
            @RequestBody CreateInterviewRequest request) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.createInterview(studentId, request);
    }

    /**
     * GET /api/core/interviews
     *
     * Lịch sử phỏng vấn của sinh viên.
     */
    @GetMapping
    public List<InterviewSessionResponse> getInterviews() {

        String studentId = CurrentUser.getStudentId();

        return interviewService.getInterviews(studentId);
    }

    /**
     * GET /api/core/interviews/{sessionId}
     *
     * Trạng thái phiên + danh sách câu hỏi (Frontend gọi định kỳ).
     *
     * PREPARING
     * READY
     * IN_PROGRESS
     * FINISHING
     * COMPLETED
     * FAILED
     */
    @GetMapping("/{sessionId}")
    public InterviewSessionResponse getInterview(
            @PathVariable UUID sessionId) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.getInterview(studentId, sessionId);
    }

    /**
     * POST /api/core/interviews/{sessionId}/answers (JSON)
     *
     * Trả lời bằng văn bản
     * -> INTERVIEW_EVALUATION_REQUEST -> RabbitMQ -> AI Engine
     */
    @PostMapping(value = "/{sessionId}/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
    public InterviewAnswerResponse submitTextAnswer(
            @PathVariable UUID sessionId,
            @RequestBody SubmitAnswerRequest request) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.submitTextAnswer(studentId, sessionId, request);
    }

    /**
     * POST /api/core/interviews/{sessionId}/answers (multipart)
     *
     * Trả lời bằng giọng nói
     * -> INTERVIEW_STT_REQUEST -> RabbitMQ -> AI Engine
     */
    @PostMapping(value = "/{sessionId}/answers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public InterviewAnswerResponse submitAudioAnswer(
            @PathVariable UUID sessionId,
            @RequestParam("questionId") UUID questionId,
            @RequestPart("file") MultipartFile file) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.submitAudioAnswer(studentId, sessionId, questionId, file);
    }

    /**
     * POST /api/core/interviews/{sessionId}/questions/{questionId}/skip
     *
     * Bỏ qua câu hỏi (UC03 A2), tính 0 điểm.
     */
    @PostMapping("/{sessionId}/questions/{questionId}/skip")
    public InterviewAnswerResponse skipQuestion(
            @PathVariable UUID sessionId,
            @PathVariable UUID questionId) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.skipQuestion(studentId, sessionId, questionId);
    }

    /**
     * POST /api/core/interviews/{sessionId}/finish
     *
     * Kết thúc phiên. Trả 409 nếu còn câu trả lời chưa xác nhận.
     */
    @PostMapping("/{sessionId}/finish")
    public InterviewSessionResponse finishInterview(
            @PathVariable UUID sessionId) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.finishInterview(studentId, sessionId);
    }

    /**
     * GET /api/core/interviews/{sessionId}/report
     *
     * Interview Report. Trả 404 khi báo cáo chưa sẵn sàng.
     */
    @GetMapping("/{sessionId}/report")
    public InterviewReportResponse getReport(
            @PathVariable UUID sessionId) {

        String studentId = CurrentUser.getStudentId();

        return interviewService.getReport(studentId, sessionId);
    }
}
