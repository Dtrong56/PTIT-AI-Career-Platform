package com.ptit.core_platform_service.service;

import com.ptit.core_platform_service.dto.interview.ConfirmAnswerRequest;
import com.ptit.core_platform_service.dto.interview.CreateInterviewRequest;
import com.ptit.core_platform_service.dto.interview.InterviewAnswerResponse;
import com.ptit.core_platform_service.dto.interview.InterviewReportResponse;
import com.ptit.core_platform_service.dto.interview.InterviewSessionResponse;
import com.ptit.core_platform_service.dto.interview.SubmitAnswerRequest;
import com.ptit.core_platform_service.messaging.InterviewEvaluationResult;
import com.ptit.core_platform_service.messaging.InterviewQuestionResult;
import com.ptit.core_platform_service.messaging.InterviewReportResult;
import com.ptit.core_platform_service.messaging.InterviewSttResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface InterviewService {

        /**
         * Khởi tạo phiên AI Mock Interview (SD 4.4.4.1).
         *
         * Flow:
         * 1. Tìm Analysis, kiểm tra thuộc sinh viên và đã COMPLETED.
         * 2. Tạo InterviewSession = PREPARING.
         * 3. Gửi INTERVIEW_QUESTION_REQUEST kèm CV, JD và Skill Gap.
         * 4. Trả sessionId + PREPARING cho Frontend.
         */
        InterviewSessionResponse createInterview(
                        String studentId,
                        CreateInterviewRequest request);

        /**
         * Lịch sử phỏng vấn của sinh viên (không kèm câu hỏi).
         */
        List<InterviewSessionResponse> getInterviews(String studentId);

        /**
         * Trạng thái phiên + danh sách câu hỏi.
         * Frontend gọi định kỳ khi đang chờ sinh câu hỏi (SD 4.4.4.2a).
         */
        InterviewSessionResponse getInterview(
                        String studentId,
                        UUID sessionId);

        /**
         * Trả lời bằng văn bản (SD 4.4.4.3).
         *
         * Flow:
         * 1. Kiểm tra phiên READY/IN_PROGRESS và câu hỏi thuộc phiên.
         * 2. Lưu câu trả lời = SUBMITTED, phiên = IN_PROGRESS.
         * 3. Gửi INTERVIEW_EVALUATION_REQUEST.
         */
        InterviewAnswerResponse submitTextAnswer(
                        String studentId,
                        UUID sessionId,
                        SubmitAnswerRequest request);

        /**
         * Trả lời bằng giọng nói (SD 4.4.4.3).
         *
         * Flow:
         * 1. Kiểm tra như trả lời văn bản.
         * 2. Lưu file âm thanh, câu trả lời = TRANSCRIBING.
         * 3. Gửi INTERVIEW_STT_REQUEST.
         */
        InterviewAnswerResponse submitAudioAnswer(
                        String studentId,
                        UUID sessionId,
                        UUID questionId,
                        MultipartFile file);

        /**
         * Bỏ qua câu hỏi (UC03 A2). Câu bỏ qua tính 0 điểm.
         */
        InterviewAnswerResponse skipQuestion(
                        String studentId,
                        UUID sessionId,
                        UUID questionId);

        /**
         * Trạng thái câu trả lời + transcript (SD 4.4.4.4a).
         */
        InterviewAnswerResponse getAnswer(
                        String studentId,
                        UUID answerId);

        /**
         * Sinh viên sửa (nếu cần) và xác nhận văn bản nhận dạng (SD 4.4.4.4a).
         *
         * Flow:
         * 1. Câu trả lời phải đang WAITING_CONFIRM.
         * 2. Lưu answerText đã xác nhận, câu trả lời = SUBMITTED.
         * 3. Gửi INTERVIEW_EVALUATION_REQUEST.
         */
        InterviewAnswerResponse confirmAnswer(
                        String studentId,
                        UUID answerId,
                        ConfirmAnswerRequest request);

        /**
         * Kết thúc phiên phỏng vấn (SD 4.4.4.6).
         *
         * Flow:
         * 1. Còn câu TRANSCRIBING / WAITING_CONFIRM -> 409, không đổi trạng thái.
         * 2. Câu chưa trả lời -> SKIPPED (0 điểm).
         * 3. Phiên = FINISHING.
         * 4. Không còn câu SUBMITTED -> gửi INTERVIEW_REPORT_REQUEST,
         * ngược lại chờ handleEvaluationCompleted gửi.
         */
        InterviewSessionResponse finishInterview(
                        String studentId,
                        UUID sessionId);

        /**
         * Interview Report của phiên đã COMPLETED.
         */
        InterviewReportResponse getReport(
                        String studentId,
                        UUID sessionId);

        /**
         * Nhận bộ câu hỏi từ AI Engine.
         * Lỗi -> phiên FAILED; thành công -> lưu câu hỏi, phiên READY.
         */
        void handleQuestionsGenerated(InterviewQuestionResult result);

        /**
         * Nhận văn bản nhận dạng từ AI Engine.
         * Lỗi / rỗng -> STT_FAILED; thành công -> WAITING_CONFIRM.
         */
        void handleSttCompleted(InterviewSttResult result);

        /**
         * Nhận kết quả chấm từ AI Engine.
         * Lỗi -> EVALUATION_FAILED (không gửi lại); thành công -> EVALUATED.
         * Sau đó nếu phiên FINISHING và hết câu SUBMITTED -> gửi
         * INTERVIEW_REPORT_REQUEST.
         */
        void handleEvaluationCompleted(InterviewEvaluationResult result);

        /**
         * Nhận Interview Report từ AI Engine.
         * Lưu báo cáo, phiên COMPLETED, gửi INTERVIEW_RESULT sang Dashboard.
         */
        void handleReportCompleted(InterviewReportResult result);
}
