package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.dto.interview.ConfirmAnswerRequest;
import com.ptit.core_platform_service.dto.interview.CreateInterviewRequest;
import com.ptit.core_platform_service.dto.interview.DashboardInterviewResult;
import com.ptit.core_platform_service.dto.interview.InterviewAnswerResponse;
import com.ptit.core_platform_service.dto.interview.InterviewQuestionResponse;
import com.ptit.core_platform_service.dto.interview.InterviewReportResponse;
import com.ptit.core_platform_service.dto.interview.InterviewSessionResponse;
import com.ptit.core_platform_service.dto.interview.SubmitAnswerRequest;
import com.ptit.core_platform_service.entity.Analysis;
import com.ptit.core_platform_service.entity.CV;
import com.ptit.core_platform_service.entity.InterviewAnswer;
import com.ptit.core_platform_service.entity.InterviewQuestion;
import com.ptit.core_platform_service.entity.InterviewReport;
import com.ptit.core_platform_service.entity.InterviewSession;
import com.ptit.core_platform_service.entity.JD;
import com.ptit.core_platform_service.entity.enums.AnalysisStatus;
import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import com.ptit.core_platform_service.entity.enums.AnswerType;
import com.ptit.core_platform_service.entity.enums.InterviewStatus;
import com.ptit.core_platform_service.entity.enums.MatchStatus;
import com.ptit.core_platform_service.exception.ResourceNotFoundException;
import com.ptit.core_platform_service.messaging.CoreMessageProducer;
import com.ptit.core_platform_service.messaging.InterviewEvaluationItem;
import com.ptit.core_platform_service.messaging.InterviewEvaluationRequest;
import com.ptit.core_platform_service.messaging.InterviewEvaluationResult;
import com.ptit.core_platform_service.messaging.InterviewQuestionItem;
import com.ptit.core_platform_service.messaging.InterviewQuestionRequest;
import com.ptit.core_platform_service.messaging.InterviewQuestionResult;
import com.ptit.core_platform_service.messaging.InterviewReportRequest;
import com.ptit.core_platform_service.messaging.InterviewReportResult;
import com.ptit.core_platform_service.messaging.InterviewSttRequest;
import com.ptit.core_platform_service.messaging.InterviewSttResult;
import com.ptit.core_platform_service.messaging.SkillGapResult;
import com.ptit.core_platform_service.messaging.SuggestedAnswerItem;
import com.ptit.core_platform_service.repository.AnalysisRepository;
import com.ptit.core_platform_service.repository.InterviewAnswerRepository;
import com.ptit.core_platform_service.repository.InterviewSessionRepository;
import com.ptit.core_platform_service.service.InterviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewServiceImpl implements InterviewService {

        // Câu trả lời đang chờ STT hoặc chờ sinh viên xác nhận: chặn kết thúc phiên
        // (6.1 #9)
        private static final Set<AnswerStatus> UNCONFIRMED_STATUSES = EnumSet.of(
                        AnswerStatus.TRANSCRIBING,
                        AnswerStatus.WAITING_CONFIRM);

        // Câu trả lời lỗi được phép gửi lại (6.1 #15)
        private static final Set<AnswerStatus> RESUBMITTABLE_STATUSES = EnumSet.of(
                        AnswerStatus.STT_FAILED,
                        AnswerStatus.EVALUATION_FAILED);

        private static final Set<InterviewStatus> ANSWERABLE_SESSION_STATUSES = EnumSet.of(
                        InterviewStatus.READY,
                        InterviewStatus.IN_PROGRESS);

        private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
        };

        private final InterviewSessionRepository sessionRepository;
        private final InterviewAnswerRepository answerRepository;
        private final AnalysisRepository analysisRepository;
        private final CoreMessageProducer messageProducer;
        private final ObjectMapper objectMapper;

        @Value("${app.interview.audio-dir:uploads/interview-audio}")
        private String audioDir;

        @Value("${app.interview.number-of-questions:5}")
        private int numberOfQuestions;

        // ============================================================
        // KHỞI TẠO PHIÊN (SD 4.4.4.1)
        // ============================================================

        @Override
        @Transactional
        public InterviewSessionResponse createInterview(
                        String studentId,
                        CreateInterviewRequest request) {

                if (request == null || request.analysisId() == null) {
                        throw new IllegalArgumentException("analysisId is required");
                }

                // ==========================================
                // 1. Tìm Analysis và kiểm tra quyền sở hữu
                // ==========================================

                Analysis analysis = analysisRepository.findById(request.analysisId())
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Analysis not found: " + request.analysisId()));

                CV cv = analysis.getCv();
                JD jd = analysis.getJd();

                if (!isOwner(cv, studentId)) {
                        throw new ResourceNotFoundException(
                                        "Analysis not found: " + request.analysisId());
                }

                // ==========================================
                // 2. Phải có kết quả phân tích CV-JD COMPLETED (UC03 A1)
                // ==========================================

                if (analysis.getStatus() != AnalysisStatus.COMPLETED) {
                        throw new IllegalStateException(
                                        "Cần hoàn thành phân tích CV–JD trước khi bắt đầu phỏng vấn");
                }

                if (isBlank(cv.getStructuredContent()) || isBlank(jd.getStructuredContent())) {
                        throw new IllegalStateException("CV or JD structured content is empty");
                }

                // ==========================================
                // 3. Tạo phiên = PREPARING
                // ==========================================

                InterviewSession session = InterviewSession.builder()
                                .analysis(analysis)
                                .jdPosition(jd.getJdPosition())
                                .status(InterviewStatus.PREPARING)
                                .createdAt(LocalDateTime.now())
                                .build();

                session = sessionRepository.save(session);

                // ==========================================
                // 4. Gửi yêu cầu sinh câu hỏi, ưu tiên kỹ năng trong Skill Gap
                // ==========================================

                List<SkillGapResult> skillGaps = analysis.getSkillGaps() == null
                                ? List.of()
                                : analysis.getSkillGaps()
                                                .stream()
                                                .filter(gap -> gap.getMatchStatus() != MatchStatus.MATCHED)
                                                .map(gap -> new SkillGapResult(
                                                                gap.getSkillName(),
                                                                gap.getType(),
                                                                gap.getMatchStatus(),
                                                                gap.getScore(),
                                                                gap.getEvidence(),
                                                                gap.getRequirementGroup(),
                                                                gap.getRequirementOperator()))
                                                .toList();

                messageProducer.sendInterviewQuestionRequest(
                                new InterviewQuestionRequest(
                                                session.getSessionId(),
                                                cv.getCvId(),
                                                jd.getJdId(),
                                                cv.getStructuredContent(),
                                                jd.getStructuredContent(),
                                                skillGaps,
                                                numberOfQuestions));

                return toSessionResponse(session, true);
        }

        @Override
        @Transactional(readOnly = true)
        public List<InterviewSessionResponse> getInterviews(String studentId) {

                return sessionRepository.findByStudentId(studentId)
                                .stream()
                                .map(session -> toSessionResponse(session, false))
                                .toList();
        }

        @Override
        @Transactional(readOnly = true)
        public InterviewSessionResponse getInterview(
                        String studentId,
                        UUID sessionId) {

                return toSessionResponse(getOwnedSession(studentId, sessionId), true);
        }

        // ============================================================
        // TRẢ LỜI (SD 4.4.4.3)
        // ============================================================

        @Override
        @Transactional
        public InterviewAnswerResponse submitTextAnswer(
                        String studentId,
                        UUID sessionId,
                        SubmitAnswerRequest request) {

                if (request == null || request.questionId() == null) {
                        throw new IllegalArgumentException("questionId is required");
                }

                if (isBlank(request.answerText())) {
                        throw new IllegalArgumentException("Câu trả lời không được để trống");
                }

                InterviewSession session = getOwnedSession(studentId, sessionId);
                InterviewQuestion question = getAnswerableQuestion(session, request.questionId());

                InterviewAnswer answer = prepareAnswer(question);
                answer.setAnswerType(AnswerType.TEXT);
                answer.setAnswerText(request.answerText().trim());
                answer.setStatus(AnswerStatus.SUBMITTED);

                session.setStatus(InterviewStatus.IN_PROGRESS);
                answer = answerRepository.save(answer);

                sendEvaluationRequest(answer);

                return toAnswerResponse(answer);
        }

        @Override
        @Transactional
        public InterviewAnswerResponse submitAudioAnswer(
                        String studentId,
                        UUID sessionId,
                        UUID questionId,
                        MultipartFile file) {

                if (questionId == null) {
                        throw new IllegalArgumentException("questionId is required");
                }

                validateAudioFile(file);

                InterviewSession session = getOwnedSession(studentId, sessionId);
                InterviewQuestion question = getAnswerableQuestion(session, questionId);

                byte[] audioData;
                Path audioPath;

                try {
                        audioData = file.getBytes();
                        audioPath = saveAudioFile(sessionId, questionId, file.getOriginalFilename(), audioData);
                } catch (IOException e) {
                        throw new UncheckedIOException("Cannot store audio file", e);
                }

                InterviewAnswer answer = prepareAnswer(question);
                answer.setAnswerType(AnswerType.AUDIO);
                answer.setAudioPath(audioPath.toString());
                answer.setStatus(AnswerStatus.TRANSCRIBING);

                session.setStatus(InterviewStatus.IN_PROGRESS);
                answer = answerRepository.save(answer);

                // Gửi dữ liệu file như CVPreprocessingRequest (6.3: báo cáo gửi đường dẫn file)
                messageProducer.sendInterviewSttRequest(
                                new InterviewSttRequest(
                                                answer.getAnswerId(),
                                                file.getOriginalFilename(),
                                                file.getContentType(),
                                                audioData));

                return toAnswerResponse(answer);
        }

        @Override
        @Transactional
        public InterviewAnswerResponse skipQuestion(
                        String studentId,
                        UUID sessionId,
                        UUID questionId) {

                InterviewSession session = getOwnedSession(studentId, sessionId);
                InterviewQuestion question = getAnswerableQuestion(session, questionId);

                InterviewAnswer answer = prepareAnswer(question);
                answer.setStatus(AnswerStatus.SKIPPED);

                session.setStatus(InterviewStatus.IN_PROGRESS);

                return toAnswerResponse(answerRepository.save(answer));
        }

        @Override
        @Transactional(readOnly = true)
        public InterviewAnswerResponse getAnswer(
                        String studentId,
                        UUID answerId) {

                return toAnswerResponse(getOwnedAnswer(studentId, answerId));
        }

        @Override
        @Transactional
        public InterviewAnswerResponse confirmAnswer(
                        String studentId,
                        UUID answerId,
                        ConfirmAnswerRequest request) {

                if (request == null || isBlank(request.answerText())) {
                        throw new IllegalArgumentException("Câu trả lời không được để trống");
                }

                InterviewAnswer answer = getOwnedAnswer(studentId, answerId);

                if (answer.getStatus() != AnswerStatus.WAITING_CONFIRM) {
                        throw new IllegalStateException("Câu trả lời không ở trạng thái chờ xác nhận");
                }

                // Chấm trên văn bản sinh viên đã xác nhận (BC 4.1.5.4)
                answer.setAnswerText(request.answerText().trim());
                answer.setStatus(AnswerStatus.SUBMITTED);

                answer = answerRepository.save(answer);

                sendEvaluationRequest(answer);

                return toAnswerResponse(answer);
        }

        // ============================================================
        // KẾT THÚC PHIÊN (SD 4.4.4.6)
        // ============================================================

        @Override
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public InterviewSessionResponse finishInterview(
                        String studentId,
                        UUID sessionId) {

                // Khóa phiên để không chạy song song với handleEvaluationCompleted
                InterviewSession session = sessionRepository.findByIdForUpdate(sessionId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Interview session not found: " + sessionId));

                if (!isOwner(session.getAnalysis().getCv(), studentId)) {
                        throw new ResourceNotFoundException("Interview session not found: " + sessionId);
                }

                // Gọi lại khi đã kết thúc: trả trạng thái hiện tại
                if (session.getStatus() == InterviewStatus.FINISHING
                                || session.getStatus() == InterviewStatus.COMPLETED) {
                        return toSessionResponse(session, true);
                }

                if (!ANSWERABLE_SESSION_STATUSES.contains(session.getStatus())) {
                        throw new IllegalStateException("Phiên phỏng vấn chưa sẵn sàng hoặc đã lỗi");
                }

                // ==========================================
                // 1. Còn câu chưa xác nhận -> 409, không đổi trạng thái (6.1 #9)
                // ==========================================

                boolean hasUnconfirmed = session.getQuestions()
                                .stream()
                                .map(InterviewQuestion::getAnswer)
                                .filter(Objects::nonNull)
                                .anyMatch(answer -> UNCONFIRMED_STATUSES.contains(answer.getStatus()));

                if (hasUnconfirmed) {
                        throw new IllegalStateException("Bạn còn câu trả lời chưa xác nhận");
                }

                // ==========================================
                // 2. Câu chưa trả lời -> SKIPPED, 0 điểm (6.1 #11)
                // ==========================================

                for (InterviewQuestion question : session.getQuestions()) {
                        if (question.getAnswer() == null) {
                                InterviewAnswer skipped = prepareAnswer(question);
                                skipped.setStatus(AnswerStatus.SKIPPED);
                                answerRepository.save(skipped);
                        }
                }

                // ==========================================
                // 3. Phiên = FINISHING, gửi report nếu không còn câu đang chấm
                // ==========================================

                session.setStatus(InterviewStatus.FINISHING);

                requestReportIfReady(session);

                return toSessionResponse(sessionRepository.save(session), true);
        }

        @Override
        @Transactional(readOnly = true)
        public InterviewReportResponse getReport(
                        String studentId,
                        UUID sessionId) {

                InterviewSession session = getOwnedSession(studentId, sessionId);
                InterviewReport report = session.getReport();

                if (session.getStatus() != InterviewStatus.COMPLETED || report == null) {
                        throw new ResourceNotFoundException("Interview report is not ready: " + sessionId);
                }

                return new InterviewReportResponse(
                                session.getSessionId(),
                                session.getJdPosition(),
                                report.getInterviewScore(),
                                report.getAvgTechnicalScore(),
                                report.getAvgStructureScore(),
                                report.getAvgClarityScore(),
                                readList(report.getStrengths()),
                                readList(report.getWeaknesses()),
                                readList(report.getImprovementSuggestions()),
                                report.getCreatedAt(),
                                toQuestionResponses(session));
        }

        // ============================================================
        // KẾT QUẢ TỪ AI ENGINE
        // ============================================================
        // Không tìm thấy bản ghi hoặc trạng thái không khớp (message gửi lại):
        // ghi log và bỏ qua, không ném exception để message không bị
        // RabbitMQ gửi lại liên tục.

        @Override
        @Transactional
        public void handleQuestionsGenerated(InterviewQuestionResult result) {

                InterviewSession session = sessionRepository.findById(result.sessionId()).orElse(null);

                if (session == null) {
                        log.warn("[INTERVIEW] Question result for unknown session: {}", result.sessionId());
                        return;
                }

                if (session.getStatus() != InterviewStatus.PREPARING) {
                        log.warn("[INTERVIEW] Ignore question result, sessionId={}, status={}",
                                        session.getSessionId(), session.getStatus());
                        return;
                }

                if (!result.success() || result.questions() == null || result.questions().isEmpty()) {
                        log.error("[INTERVIEW] Question generation failed: sessionId={}, error={}",
                                        session.getSessionId(), result.errorMessage());

                        session.setStatus(InterviewStatus.FAILED);
                        sessionRepository.save(session);
                        return;
                }

                session.getQuestions().clear();

                int index = 1;
                for (InterviewQuestionItem item : result.questions()) {
                        session.getQuestions().add(
                                        InterviewQuestion.builder()
                                                        .session(session)
                                                        .orderIndex(item.orderIndex() != null ? item.orderIndex()
                                                                        : index)
                                                        .content(item.content())
                                                        .questionType(item.questionType())
                                                        .targetSkill(item.targetSkill())
                                                        .build());
                        index++;
                }

                session.setTotalQuestions(session.getQuestions().size());
                session.setStatus(InterviewStatus.READY);

                sessionRepository.save(session);
        }

        @Override
        @Transactional
        public void handleSttCompleted(InterviewSttResult result) {

                InterviewAnswer answer = answerRepository.findById(result.answerId()).orElse(null);

                if (answer == null || answer.getStatus() != AnswerStatus.TRANSCRIBING) {
                        log.warn("[INTERVIEW] Ignore STT result: answerId={}", result.answerId());
                        return;
                }

                if (!result.success() || isBlank(result.transcript())) {
                        log.warn("[INTERVIEW] STT failed: answerId={}, error={}",
                                        answer.getAnswerId(), result.errorMessage());

                        answer.setStatus(AnswerStatus.STT_FAILED);
                } else {
                        answer.setTranscript(result.transcript().trim());
                        answer.setStatus(AnswerStatus.WAITING_CONFIRM);
                }

                answerRepository.save(answer);
        }

        @Override
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public void handleEvaluationCompleted(InterviewEvaluationResult result) {

                InterviewAnswer answer = answerRepository.findById(result.answerId()).orElse(null);

                if (answer == null) {
                        log.warn("[INTERVIEW] Evaluation result for unknown answer: {}", result.answerId());
                        return;
                }

                // Khóa phiên trước khi đọc các câu khác (cùng khóa với finishInterview)
                UUID sessionId = answer.getQuestion().getSession().getSessionId();
                InterviewSession session = sessionRepository.findByIdForUpdate(sessionId).orElseThrow();

                if (answer.getStatus() != AnswerStatus.SUBMITTED) {
                        log.warn("[INTERVIEW] Ignore evaluation result, answerId={}, status={}",
                                        answer.getAnswerId(), answer.getStatus());
                        return;
                }

                if (!result.success()) {
                        // Lỗi là dừng, không tự gửi lại; sinh viên có thể gửi lại câu trả lời (6.1 #15)
                        log.error("[INTERVIEW] Evaluation failed: answerId={}, error={}",
                                        answer.getAnswerId(), result.errorMessage());

                        answer.setStatus(AnswerStatus.EVALUATION_FAILED);
                } else {
                        answer.setTechnicalScore(result.technicalScore());
                        answer.setStructureScore(result.structureScore());
                        answer.setClarityScore(result.clarityScore());
                        answer.setTotalScore(result.totalScore());
                        answer.setStrengths(writeList(result.strengths()));
                        answer.setWeaknesses(writeList(result.weaknesses()));
                        answer.setSuggestedAnswer(result.suggestedAnswer());
                        answer.setStatus(AnswerStatus.EVALUATED);
                        answer.setEvaluatedAt(LocalDateTime.now());
                }

                answerRepository.save(answer);

                // Cả thành công lẫn lỗi đều có thể là câu cuối đang chờ (SD 4.4.4.5a)
                requestReportIfReady(session);
        }

        @Override
        @Transactional
        public void handleReportCompleted(InterviewReportResult result) {

                InterviewSession session = sessionRepository.findById(result.sessionId()).orElse(null);

                if (session == null || session.getStatus() != InterviewStatus.FINISHING) {
                        log.warn("[INTERVIEW] Ignore report result: sessionId={}", result.sessionId());
                        return;
                }

                if (!result.success()) {
                        log.error("[INTERVIEW] Report generation failed: sessionId={}, error={}",
                                        session.getSessionId(), result.errorMessage());

                        session.setStatus(InterviewStatus.FAILED);
                        sessionRepository.save(session);
                        return;
                }

                // ==========================================
                // 1. Lưu Interview Report
                // ==========================================

                InterviewReport report = InterviewReport.builder()
                                .session(session)
                                .interviewScore(result.interviewScore())
                                .avgTechnicalScore(result.avgTechnicalScore())
                                .avgStructureScore(result.avgStructureScore())
                                .avgClarityScore(result.avgClarityScore())
                                .strengths(writeList(result.strengths()))
                                .weaknesses(writeList(result.weaknesses()))
                                .improvementSuggestions(writeList(result.improvementSuggestions()))
                                .createdAt(LocalDateTime.now())
                                .build();

                session.setReport(report);

                // ==========================================
                // 2. Câu trả lời mẫu cho câu bỏ qua / lỗi (UC03 A2)
                // ==========================================

                if (result.suggestedAnswers() != null) {
                        for (SuggestedAnswerItem item : result.suggestedAnswers()) {
                                session.getQuestions()
                                                .stream()
                                                .filter(question -> question.getQuestionId().equals(item.questionId()))
                                                .map(InterviewQuestion::getAnswer)
                                                .filter(Objects::nonNull)
                                                .filter(answer -> answer.getSuggestedAnswer() == null)
                                                .forEach(answer -> answer.setSuggestedAnswer(item.suggestedAnswer()));
                        }
                }

                // ==========================================
                // 3. Phiên COMPLETED, gửi điểm sang Dashboard
                // ==========================================

                session.setStatus(InterviewStatus.COMPLETED);
                session.setCompletedAt(LocalDateTime.now());

                session = sessionRepository.save(session);

                messageProducer.sendInterviewResult(
                                new DashboardInterviewResult(
                                                session.getSessionId(),
                                                session.getAnalysis().getCv().getStudent().getStudentId(),
                                                session.getJdPosition(),
                                                report.getInterviewScore(),
                                                session.getCompletedAt()));
        }

        // ============================================================
        // HÀM HỖ TRỢ
        // ============================================================

        /**
         * Gửi INTERVIEW_REPORT_REQUEST khi phiên FINISHING và không còn câu SUBMITTED.
         * Core là bên chờ, AI Engine không giữ trạng thái (6.1 #10).
         */
        private void requestReportIfReady(InterviewSession session) {

                if (session.getStatus() != InterviewStatus.FINISHING
                                || Boolean.TRUE.equals(session.getReportRequested())) {
                        return;
                }

                boolean hasPending = session.getQuestions()
                                .stream()
                                .map(InterviewQuestion::getAnswer)
                                .filter(Objects::nonNull)
                                .anyMatch(answer -> answer.getStatus() == AnswerStatus.SUBMITTED);

                if (hasPending) {
                        return;
                }

                List<InterviewEvaluationItem> evaluations = session.getQuestions()
                                .stream()
                                .map(this::toEvaluationItem)
                                .toList();

                messageProducer.sendInterviewReportRequest(
                                new InterviewReportRequest(
                                                session.getSessionId(),
                                                session.getJdPosition(),
                                                evaluations));

                session.setReportRequested(true);
                sessionRepository.save(session);
        }

        private void sendEvaluationRequest(InterviewAnswer answer) {

                InterviewQuestion question = answer.getQuestion();
                JD jd = question.getSession().getAnalysis().getJd();

                messageProducer.sendInterviewEvaluationRequest(
                                new InterviewEvaluationRequest(
                                                answer.getAnswerId(),
                                                jd.getJdId(),
                                                question.getContent(),
                                                question.getQuestionType(),
                                                question.getTargetSkill(),
                                                answer.getAnswerText(),
                                                jd.getStructuredContent()));
        }

        /**
         * Lấy answer hiện có (chỉ khi được phép gửi lại) hoặc tạo answer mới,
         * xóa dữ liệu của lần trả lời trước.
         */
        private InterviewAnswer prepareAnswer(InterviewQuestion question) {

                InterviewAnswer answer = question.getAnswer();

                if (answer == null) {
                        answer = InterviewAnswer.builder()
                                        .question(question)
                                        .build();
                        question.setAnswer(answer);
                } else if (!RESUBMITTABLE_STATUSES.contains(answer.getStatus())) {
                        throw new IllegalStateException("Câu hỏi này đã được trả lời");
                }

                answer.setAnswerType(null);
                answer.setAnswerText(null);
                answer.setTranscript(null);
                answer.setAudioPath(null);
                answer.setTechnicalScore(null);
                answer.setStructureScore(null);
                answer.setClarityScore(null);
                answer.setTotalScore(null);
                answer.setStrengths(null);
                answer.setWeaknesses(null);
                answer.setSuggestedAnswer(null);
                answer.setEvaluatedAt(null);
                answer.setAnsweredAt(LocalDateTime.now());

                return answer;
        }

        private InterviewQuestion getAnswerableQuestion(
                        InterviewSession session,
                        UUID questionId) {

                if (!ANSWERABLE_SESSION_STATUSES.contains(session.getStatus())) {
                        throw new IllegalStateException(
                                        "Phiên phỏng vấn không ở trạng thái cho phép trả lời");
                }

                return session.getQuestions()
                                .stream()
                                .filter(question -> question.getQuestionId().equals(questionId))
                                .findFirst()
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Question not found in session: " + questionId));
        }

        private InterviewSession getOwnedSession(
                        String studentId,
                        UUID sessionId) {

                InterviewSession session = sessionRepository.findById(sessionId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Interview session not found: " + sessionId));

                // Không thuộc sinh viên: trả 404 để không lộ dữ liệu của người khác
                if (!isOwner(session.getAnalysis().getCv(), studentId)) {
                        throw new ResourceNotFoundException("Interview session not found: " + sessionId);
                }

                return session;
        }

        private InterviewAnswer getOwnedAnswer(
                        String studentId,
                        UUID answerId) {

                InterviewAnswer answer = answerRepository.findById(answerId)
                                .orElseThrow(() -> new ResourceNotFoundException(
                                                "Answer not found: " + answerId));

                if (!isOwner(answer.getQuestion().getSession().getAnalysis().getCv(), studentId)) {
                        throw new ResourceNotFoundException("Answer not found: " + answerId);
                }

                return answer;
        }

        private boolean isOwner(CV cv, String studentId) {
                return studentId != null
                                && cv != null
                                && cv.getStudent() != null
                                && studentId.equals(cv.getStudent().getStudentId());
        }

        private void validateAudioFile(MultipartFile file) {

                if (file == null || file.isEmpty()) {
                        throw new IllegalArgumentException("Audio file must not be empty");
                }

                String contentType = file.getContentType();

                if (contentType == null || !contentType.toLowerCase().startsWith("audio/")) {
                        throw new IllegalArgumentException("File must be an audio file");
                }
        }

        private Path saveAudioFile(
                        UUID sessionId,
                        UUID questionId,
                        String originalFilename,
                        byte[] data) throws IOException {

                Path directory = Paths.get(audioDir, sessionId.toString());
                Files.createDirectories(directory);

                String extension = "";
                if (originalFilename != null && originalFilename.contains(".")) {
                        extension = originalFilename.substring(originalFilename.lastIndexOf('.'));
                }

                Path target = directory.resolve(
                                questionId + "-" + System.currentTimeMillis() + extension);

                Files.write(target, data);

                return target;
        }

        private boolean isBlank(String value) {
                return value == null || value.isBlank();
        }

        private String writeList(List<String> values) {
                return objectMapper.writeValueAsString(
                                values == null ? List.of() : values);
        }

        private List<String> readList(String json) {

                if (isBlank(json)) {
                        return Collections.emptyList();
                }

                return objectMapper.readValue(json, STRING_LIST);
        }

        // ============================================================
        // MAPPING
        // ============================================================

        private InterviewEvaluationItem toEvaluationItem(InterviewQuestion question) {

                InterviewAnswer answer = question.getAnswer();
                boolean evaluated = answer != null && answer.getStatus() == AnswerStatus.EVALUATED;

                return new InterviewEvaluationItem(
                                question.getQuestionId(),
                                question.getOrderIndex(),
                                question.getContent(),
                                question.getQuestionType(),
                                question.getTargetSkill(),
                                answer != null ? answer.getStatus() : AnswerStatus.SKIPPED,
                                answer != null ? answer.getAnswerText() : null,
                                evaluated ? answer.getTechnicalScore() : null,
                                evaluated ? answer.getStructureScore() : null,
                                evaluated ? answer.getClarityScore() : null,
                                evaluated ? answer.getTotalScore() : null,
                                evaluated ? readList(answer.getStrengths()) : List.of(),
                                evaluated ? readList(answer.getWeaknesses()) : List.of(),
                                evaluated ? answer.getSuggestedAnswer() : null);
        }

        private InterviewSessionResponse toSessionResponse(
                        InterviewSession session,
                        boolean includeQuestions) {

                return new InterviewSessionResponse(
                                session.getSessionId(),
                                session.getAnalysis().getAnalysisId(),
                                session.getJdPosition(),
                                session.getStatus(),
                                session.getTotalQuestions(),
                                session.getCreatedAt(),
                                session.getCompletedAt(),
                                includeQuestions ? toQuestionResponses(session) : List.of());
        }

        private List<InterviewQuestionResponse> toQuestionResponses(InterviewSession session) {

                List<InterviewQuestionResponse> responses = new ArrayList<>();

                for (InterviewQuestion question : session.getQuestions()) {
                        responses.add(new InterviewQuestionResponse(
                                        question.getQuestionId(),
                                        question.getOrderIndex(),
                                        question.getContent(),
                                        question.getQuestionType(),
                                        question.getTargetSkill(),
                                        question.getAnswer() != null
                                                        ? toAnswerResponse(question.getAnswer())
                                                        : null));
                }

                return responses;
        }

        private InterviewAnswerResponse toAnswerResponse(InterviewAnswer answer) {

                return new InterviewAnswerResponse(
                                answer.getAnswerId(),
                                answer.getQuestion().getQuestionId(),
                                answer.getAnswerType(),
                                answer.getStatus(),
                                answer.getTranscript(),
                                answer.getAnswerText(),
                                answer.getTechnicalScore(),
                                answer.getStructureScore(),
                                answer.getClarityScore(),
                                answer.getTotalScore(),
                                readList(answer.getStrengths()),
                                readList(answer.getWeaknesses()),
                                answer.getSuggestedAnswer(),
                                answer.getAnsweredAt(),
                                answer.getEvaluatedAt());
        }
}
