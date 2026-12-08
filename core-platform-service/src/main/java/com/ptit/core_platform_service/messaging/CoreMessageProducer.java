package com.ptit.core_platform_service.messaging;

import com.ptit.core_platform_service.config.RabbitMQConfig;
import com.ptit.core_platform_service.dto.analysis.DashboardAnalysisResult;
import com.ptit.core_platform_service.dto.interview.DashboardInterviewResult;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class CoreMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * Gửi yêu cầu tiền xử lý JD đến AI Engine.
     *
     * Routing key:
     * JD_PREPROCESSING_REQUEST
     */
    public void sendJDPreprocessingRequest(JDPreprocessingRequest request) {

        log.info("Publishing JD preprocessing: jdId={}", request.jdId());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.JD_PREPROCESSING_REQUEST,
                request);
    }

    /**
     * Gửi yêu cầu tiền xử lý CV đến AI Engine.
     *
     * Routing key:
     * CV_PREPROCESSING_REQUEST
     */
    public void sendCVPreprocessingRequest(CVPreprocessingRequest request) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CV_PREPROCESSING_REQUEST,
                request);
    }

    /**
     * Gửi yêu cầu phân tích CV-JD đến AI Engine.
     *
     * Routing key:
     * CV_ANALYSIS_REQUEST
     */
    public void sendAnalysisRequest(CVAnalysisRequest request) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CV_ANALYSIS_REQUEST,
                request);
    }

    /**
     * Thông báo cho Dashboard rằng một CV mới đã được thêm.
     *
     * Routing key:
     * CV_ADD_REQUEST
     */
    public void sendCVAddEvent(Object message) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CV_ADD_REQUEST,
                message);
    }

    /**
     * Thông báo cho Dashboard rằng một JD mới đã được thêm.
     *
     * Routing key:
     * JD_ADD_REQUEST
     */
    public void sendJDAddEvent(Object message) {

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.JD_ADD_REQUEST,
                message);
    }

    /**
     * Gửi kết quả phân tích đã được Core lưu thành công
     * sang Dashboard Service.
     *
     * Routing key:
     * CV_ANALYSIS_RESULT
     */
    public void sendAnalysisResult(DashboardAnalysisResult result) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.CV_ANALYSIS_RESULT,
                result);
    }

    // =========================
    // AI MOCK INTERVIEW
    // =========================

    /**
     * Gửi yêu cầu sinh câu hỏi phỏng vấn đến AI Engine.
     *
     * Routing key:
     * INTERVIEW_QUESTION_REQUEST
     */
    public void sendInterviewQuestionRequest(InterviewQuestionRequest request) {

        log.info("[INTERVIEW] Publishing question request: sessionId={}", request.sessionId());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.INTERVIEW_QUESTION_REQUEST,
                request);
    }

    /**
     * Gửi yêu cầu chuyển giọng nói thành văn bản đến AI Engine.
     *
     * Routing key:
     * INTERVIEW_STT_REQUEST
     */
    public void sendInterviewSttRequest(InterviewSttRequest request) {

        log.info("[INTERVIEW] Publishing STT request: answerId={}", request.answerId());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.INTERVIEW_STT_REQUEST,
                request);
    }

    /**
     * Gửi yêu cầu chấm câu trả lời theo rubric đến AI Engine.
     *
     * Routing key:
     * INTERVIEW_EVALUATION_REQUEST
     */
    public void sendInterviewEvaluationRequest(InterviewEvaluationRequest request) {

        log.info("[INTERVIEW] Publishing evaluation request: answerId={}", request.answerId());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.INTERVIEW_EVALUATION_REQUEST,
                request);
    }

    /**
     * Gửi yêu cầu tổng hợp Interview Report đến AI Engine.
     *
     * Routing key:
     * INTERVIEW_REPORT_REQUEST
     */
    public void sendInterviewReportRequest(InterviewReportRequest request) {

        log.info("[INTERVIEW] Publishing report request: sessionId={}", request.sessionId());

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.INTERVIEW_REPORT_REQUEST,
                request);
    }

    /**
     * Gửi điểm phỏng vấn của phiên đã hoàn thành sang Dashboard Service.
     *
     * Routing key:
     * INTERVIEW_RESULT
     */
    public void sendInterviewResult(DashboardInterviewResult result) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.INTERVIEW_RESULT,
                result);
    }
}