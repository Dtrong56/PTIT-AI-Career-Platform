package com.ptit.core_platform_service.service.impl;

import com.ptit.core_platform_service.dto.interview.SubmitAnswerRequest;
import com.ptit.core_platform_service.entity.Analysis;
import com.ptit.core_platform_service.entity.CV;
import com.ptit.core_platform_service.entity.InterviewAnswer;
import com.ptit.core_platform_service.entity.InterviewQuestion;
import com.ptit.core_platform_service.entity.InterviewSession;
import com.ptit.core_platform_service.entity.JD;
import com.ptit.core_platform_service.entity.Student;
import com.ptit.core_platform_service.entity.enums.AnswerStatus;
import com.ptit.core_platform_service.entity.enums.InterviewStatus;
import com.ptit.core_platform_service.entity.enums.QuestionType;
import com.ptit.core_platform_service.exception.ResourceNotFoundException;
import com.ptit.core_platform_service.messaging.CoreMessageProducer;
import com.ptit.core_platform_service.messaging.InterviewEvaluationResult;
import com.ptit.core_platform_service.messaging.InterviewReportRequest;
import com.ptit.core_platform_service.repository.AnalysisRepository;
import com.ptit.core_platform_service.repository.InterviewAnswerRepository;
import com.ptit.core_platform_service.repository.InterviewSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InterviewServiceImplTest {

    private static final String STUDENT_ID = "B21DCCN001";

    private InterviewSessionRepository sessionRepository;
    private InterviewAnswerRepository answerRepository;
    private CoreMessageProducer messageProducer;
    private InterviewServiceImpl service;

    private InterviewSession session;

    @BeforeEach
    void setUp() {
        sessionRepository = mock(InterviewSessionRepository.class);
        answerRepository = mock(InterviewAnswerRepository.class);
        messageProducer = mock(CoreMessageProducer.class);

        service = new InterviewServiceImpl(
                sessionRepository,
                answerRepository,
                mock(AnalysisRepository.class),
                messageProducer,
                JsonMapper.builder().build());

        Student student = Student.builder().studentId(STUDENT_ID).build();
        CV cv = CV.builder().cvId(UUID.randomUUID()).student(student).build();
        JD jd = JD.builder().jdId(UUID.randomUUID()).jdPosition("Backend Developer").structuredContent("{}").build();
        Analysis analysis = Analysis.builder().analysisId(UUID.randomUUID()).cv(cv).jd(jd).build();

        session = InterviewSession.builder()
                .sessionId(UUID.randomUUID())
                .analysis(analysis)
                .jdPosition("Backend Developer")
                .status(InterviewStatus.IN_PROGRESS)
                .build();

        when(sessionRepository.findById(session.getSessionId())).thenReturn(Optional.of(session));
        when(sessionRepository.findByIdForUpdate(session.getSessionId())).thenReturn(Optional.of(session));
        when(sessionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(answerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void finishWithUnconfirmedAnswerReturnsConflictAndKeepsStatus() {
        addQuestion(AnswerStatus.EVALUATED);
        addQuestion(AnswerStatus.WAITING_CONFIRM);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.finishInterview(STUDENT_ID, session.getSessionId()));

        assertEquals("Bạn còn câu trả lời chưa xác nhận", error.getMessage());
        assertEquals(InterviewStatus.IN_PROGRESS, session.getStatus());
        verify(messageProducer, never()).sendInterviewReportRequest(any());
    }

    @Test
    void finishWhileTranscribingIsAlsoBlocked() {
        addQuestion(AnswerStatus.TRANSCRIBING);

        assertThrows(IllegalStateException.class,
                () -> service.finishInterview(STUDENT_ID, session.getSessionId()));
    }

    @Test
    void finishSkipsUnansweredQuestionsAndRequestsReport() {
        addQuestion(AnswerStatus.EVALUATED);
        InterviewQuestion unanswered = addQuestion(null);
        addQuestion(AnswerStatus.EVALUATION_FAILED);

        service.finishInterview(STUDENT_ID, session.getSessionId());

        assertEquals(AnswerStatus.SKIPPED, unanswered.getAnswer().getStatus());
        assertEquals(InterviewStatus.FINISHING, session.getStatus());
        assertTrue(session.getReportRequested());

        ArgumentCaptor<InterviewReportRequest> captor = ArgumentCaptor.forClass(InterviewReportRequest.class);
        verify(messageProducer, times(1)).sendInterviewReportRequest(captor.capture());
        assertEquals(3, captor.getValue().evaluations().size());
    }

    @Test
    void finishWaitsForSubmittedAnswerThenLastEvaluationRequestsReport() {
        addQuestion(AnswerStatus.EVALUATED);
        InterviewQuestion pending = addQuestion(AnswerStatus.SUBMITTED);

        service.finishInterview(STUDENT_ID, session.getSessionId());

        assertEquals(InterviewStatus.FINISHING, session.getStatus());
        verify(messageProducer, never()).sendInterviewReportRequest(any());

        InterviewAnswer pendingAnswer = pending.getAnswer();
        when(answerRepository.findById(pendingAnswer.getAnswerId())).thenReturn(Optional.of(pendingAnswer));

        // Chấm lỗi vẫn kích hoạt report (6.1 #10, #15)
        service.handleEvaluationCompleted(new InterviewEvaluationResult(
                pendingAnswer.getAnswerId(), null, null, null, null,
                List.of(), List.of(), null, false, "Gemini error"));

        assertEquals(AnswerStatus.EVALUATION_FAILED, pendingAnswer.getStatus());
        verify(messageProducer, times(1)).sendInterviewReportRequest(any());
    }

    @Test
    void duplicateEvaluationMessageDoesNotSendReportTwice() {
        InterviewQuestion pending = addQuestion(AnswerStatus.SUBMITTED);
        service.finishInterview(STUDENT_ID, session.getSessionId());

        InterviewAnswer answer = pending.getAnswer();
        when(answerRepository.findById(answer.getAnswerId())).thenReturn(Optional.of(answer));

        InterviewEvaluationResult result = new InterviewEvaluationResult(
                answer.getAnswerId(), 3.0, 2.0, 2.0, 7.0,
                List.of("good"), List.of(), "model answer", true, null);

        service.handleEvaluationCompleted(result);
        service.handleEvaluationCompleted(result);

        verify(messageProducer, times(1)).sendInterviewReportRequest(any());
    }

    @Test
    void otherStudentCannotAccessSession() {
        assertThrows(ResourceNotFoundException.class,
                () -> service.getInterview("OTHER_STUDENT", session.getSessionId()));
        assertThrows(ResourceNotFoundException.class,
                () -> service.finishInterview("OTHER_STUDENT", session.getSessionId()));
    }

    @Test
    void failedAnswerCanBeResubmittedButEvaluatedAnswerCannot() {
        InterviewQuestion failed = addQuestion(AnswerStatus.EVALUATION_FAILED);
        InterviewQuestion evaluated = addQuestion(AnswerStatus.EVALUATED);

        service.submitTextAnswer(STUDENT_ID, session.getSessionId(),
                new SubmitAnswerRequest(failed.getQuestionId(), "new answer"));

        assertEquals(AnswerStatus.SUBMITTED, failed.getAnswer().getStatus());
        assertNull(failed.getAnswer().getTotalScore());
        verify(messageProducer, times(1)).sendInterviewEvaluationRequest(any());

        assertThrows(IllegalStateException.class,
                () -> service.submitTextAnswer(STUDENT_ID, session.getSessionId(),
                        new SubmitAnswerRequest(evaluated.getQuestionId(), "again")));
    }

    /**
     * Thêm câu hỏi vào phiên; status = null nghĩa là chưa trả lời.
     */
    private InterviewQuestion addQuestion(AnswerStatus status) {
        InterviewQuestion question = InterviewQuestion.builder()
                .questionId(UUID.randomUUID())
                .session(session)
                .orderIndex(session.getQuestions().size() + 1)
                .content("Question " + (session.getQuestions().size() + 1))
                .questionType(QuestionType.TECHNICAL)
                .build();

        if (status != null) {
            InterviewAnswer answer = InterviewAnswer.builder()
                    .answerId(UUID.randomUUID())
                    .question(question)
                    .status(status)
                    .answerText("answer")
                    .totalScore(status == AnswerStatus.EVALUATED ? 8.0 : null)
                    .build();
            question.setAnswer(answer);
        }

        session.getQuestions().add(question);
        return question;
    }
}
