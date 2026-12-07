package com.ptit.core_platform_service.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "ptit.career.exchange";

    // =========================
    // AI QUEUES
    // =========================

    public static final String AI_CV_PREPROCESSING_QUEUE = "ai.cv.preprocessing.queue";

    public static final String AI_JD_PREPROCESSING_QUEUE = "ai.jd.preprocessing.queue";

    public static final String AI_ANALYSIS_QUEUE = "ai.analysis.queue";

    public static final String AI_INTERVIEW_QUESTION_QUEUE = "ai.interview.question.queue";

    public static final String AI_INTERVIEW_STT_QUEUE = "ai.interview.stt.queue";

    public static final String AI_INTERVIEW_EVALUATION_QUEUE = "ai.interview.evaluation.queue";

    public static final String AI_INTERVIEW_REPORT_QUEUE = "ai.interview.report.queue";

    // =========================
    // CORE RESULT QUEUES
    // =========================

    public static final String CORE_CV_PREPROCESSING_RESULT_QUEUE = "core.cv.preprocessing.result.queue";

    public static final String CORE_JD_PREPROCESSING_RESULT_QUEUE = "core.jd.preprocessing.result.queue";

    public static final String CORE_ANALYSIS_RESULT_QUEUE = "core.analysis.result.queue";

    public static final String CORE_INTERVIEW_QUESTION_RESULT_QUEUE = "core.interview.question.result.queue";

    public static final String CORE_INTERVIEW_STT_RESULT_QUEUE = "core.interview.stt.result.queue";

    public static final String CORE_INTERVIEW_EVALUATION_RESULT_QUEUE = "core.interview.evaluation.result.queue";

    public static final String CORE_INTERVIEW_REPORT_RESULT_QUEUE = "core.interview.report.result.queue";

    // =========================
    // DASHBOARD QUEUES
    // =========================

    public static final String DASHBOARD_CV_ADD_QUEUE = "dashboard.cv.add.queue";

    public static final String DASHBOARD_JD_ADD_QUEUE = "dashboard.jd.add.queue";

    public static final String DASHBOARD_ANALYSIS_RESULT_QUEUE = "dashboard.analysis.result.queue";

    public static final String DASHBOARD_INTERVIEW_RESULT_QUEUE = "dashboard.interview.result.queue";

    // =========================
    // ROUTING KEYS
    // =========================

    public static final String CV_PREPROCESSING_REQUEST = "cv.preprocessing.request";

    public static final String JD_PREPROCESSING_REQUEST = "jd.preprocessing.request";

    public static final String CV_ANALYSIS_REQUEST = "cv.analysis.request";

    public static final String CV_PREPROCESSING_COMPLETED = "cv.preprocessing.completed";

    public static final String JD_PREPROCESSING_COMPLETED = "jd.preprocessing.completed";

    public static final String CV_ANALYSIS_COMPLETED = "cv.analysis.completed";

    public static final String CV_ADD_REQUEST = "cv.add.request";

    public static final String JD_ADD_REQUEST = "jd.add.request";

    public static final String CV_ANALYSIS_RESULT = "cv.analysis.result";

    // AI Mock Interview: Core -> AI Engine
    public static final String INTERVIEW_QUESTION_REQUEST = "interview.question.request";

    public static final String INTERVIEW_STT_REQUEST = "interview.stt.request";

    public static final String INTERVIEW_EVALUATION_REQUEST = "interview.evaluation.request";

    public static final String INTERVIEW_REPORT_REQUEST = "interview.report.request";

    // AI Mock Interview: AI Engine -> Core
    public static final String INTERVIEW_QUESTION_COMPLETED = "interview.question.completed";

    public static final String INTERVIEW_STT_COMPLETED = "interview.stt.completed";

    public static final String INTERVIEW_EVALUATION_COMPLETED = "interview.evaluation.completed";

    public static final String INTERVIEW_REPORT_COMPLETED = "interview.report.completed";

    // AI Mock Interview: Core -> Dashboard
    public static final String INTERVIEW_RESULT = "interview.result";

    @Bean
    public DirectExchange careerExchange() {
        return new DirectExchange(EXCHANGE);
    }

    // =========================
    // QUEUES
    // =========================

    @Bean
    public Queue aiCvPreprocessingQueue() {
        return new Queue(AI_CV_PREPROCESSING_QUEUE, true);
    }

    @Bean
    public Queue aiJdPreprocessingQueue() {
        return new Queue(AI_JD_PREPROCESSING_QUEUE, true);
    }

    @Bean
    public Queue aiAnalysisQueue() {
        return new Queue(AI_ANALYSIS_QUEUE, true);
    }

    @Bean
    public Queue coreCvPreprocessingResultQueue() {
        return new Queue(CORE_CV_PREPROCESSING_RESULT_QUEUE, true);
    }

    @Bean
    public Queue coreJdPreprocessingResultQueue() {
        return new Queue(CORE_JD_PREPROCESSING_RESULT_QUEUE, true);
    }

    @Bean
    public Queue coreAnalysisResultQueue() {
        return new Queue(CORE_ANALYSIS_RESULT_QUEUE, true);
    }

    @Bean
    public Queue dashboardCvAddQueue() {
        return new Queue(DASHBOARD_CV_ADD_QUEUE, true);
    }

    @Bean
    public Queue dashboardJdAddQueue() {
        return new Queue(DASHBOARD_JD_ADD_QUEUE, true);
    }

    @Bean
    public Queue dashboardAnalysisResultQueue() {
        return new Queue(DASHBOARD_ANALYSIS_RESULT_QUEUE, true);
    }

    @Bean
    public Queue aiInterviewQuestionQueue() {
        return new Queue(AI_INTERVIEW_QUESTION_QUEUE, true);
    }

    @Bean
    public Queue aiInterviewSttQueue() {
        return new Queue(AI_INTERVIEW_STT_QUEUE, true);
    }

    @Bean
    public Queue aiInterviewEvaluationQueue() {
        return new Queue(AI_INTERVIEW_EVALUATION_QUEUE, true);
    }

    @Bean
    public Queue aiInterviewReportQueue() {
        return new Queue(AI_INTERVIEW_REPORT_QUEUE, true);
    }

    @Bean
    public Queue coreInterviewQuestionResultQueue() {
        return new Queue(CORE_INTERVIEW_QUESTION_RESULT_QUEUE, true);
    }

    @Bean
    public Queue coreInterviewSttResultQueue() {
        return new Queue(CORE_INTERVIEW_STT_RESULT_QUEUE, true);
    }

    @Bean
    public Queue coreInterviewEvaluationResultQueue() {
        return new Queue(CORE_INTERVIEW_EVALUATION_RESULT_QUEUE, true);
    }

    @Bean
    public Queue coreInterviewReportResultQueue() {
        return new Queue(CORE_INTERVIEW_REPORT_RESULT_QUEUE, true);
    }

    @Bean
    public Queue dashboardInterviewResultQueue() {
        return new Queue(DASHBOARD_INTERVIEW_RESULT_QUEUE, true);
    }

    // =========================
    // AI REQUEST BINDINGS
    // =========================

    @Bean
    public Binding cvPreprocessingBinding(
            Queue aiCvPreprocessingQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiCvPreprocessingQueue)
                .to(careerExchange)
                .with(CV_PREPROCESSING_REQUEST);
    }

    @Bean
    public Binding jdPreprocessingBinding(
            Queue aiJdPreprocessingQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiJdPreprocessingQueue)
                .to(careerExchange)
                .with(JD_PREPROCESSING_REQUEST);
    }

    @Bean
    public Binding analysisBinding(
            Queue aiAnalysisQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiAnalysisQueue)
                .to(careerExchange)
                .with(CV_ANALYSIS_REQUEST);
    }

    // =========================
    // CORE RESULT BINDINGS
    // =========================

    @Bean
    public Binding cvPreprocessingResultBinding(
            Queue coreCvPreprocessingResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreCvPreprocessingResultQueue)
                .to(careerExchange)
                .with(CV_PREPROCESSING_COMPLETED);
    }

    @Bean
    public Binding jdPreprocessingResultBinding(
            Queue coreJdPreprocessingResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreJdPreprocessingResultQueue)
                .to(careerExchange)
                .with(JD_PREPROCESSING_COMPLETED);
    }

    @Bean
    public Binding analysisResultBinding(
            Queue coreAnalysisResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreAnalysisResultQueue)
                .to(careerExchange)
                .with(CV_ANALYSIS_COMPLETED);
    }

    // =========================
    // DASHBOARD BINDINGS
    // =========================

    @Bean
    public Binding dashboardCvAddBinding(
            Queue dashboardCvAddQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(dashboardCvAddQueue)
                .to(careerExchange)
                .with(CV_ADD_REQUEST);
    }

    @Bean
    public Binding dashboardJdAddBinding(
            Queue dashboardJdAddQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(dashboardJdAddQueue)
                .to(careerExchange)
                .with(JD_ADD_REQUEST);
    }

    @Bean
    public Binding dashboardAnalysisResultBinding(
            Queue dashboardAnalysisResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(dashboardAnalysisResultQueue)
                .to(careerExchange)
                .with(CV_ANALYSIS_RESULT);
    }

    // =========================
    // AI MOCK INTERVIEW BINDINGS
    // =========================

    @Bean
    public Binding interviewQuestionBinding(
            Queue aiInterviewQuestionQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiInterviewQuestionQueue)
                .to(careerExchange)
                .with(INTERVIEW_QUESTION_REQUEST);
    }

    @Bean
    public Binding interviewSttBinding(
            Queue aiInterviewSttQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiInterviewSttQueue)
                .to(careerExchange)
                .with(INTERVIEW_STT_REQUEST);
    }

    @Bean
    public Binding interviewEvaluationBinding(
            Queue aiInterviewEvaluationQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiInterviewEvaluationQueue)
                .to(careerExchange)
                .with(INTERVIEW_EVALUATION_REQUEST);
    }

    @Bean
    public Binding interviewReportBinding(
            Queue aiInterviewReportQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(aiInterviewReportQueue)
                .to(careerExchange)
                .with(INTERVIEW_REPORT_REQUEST);
    }

    @Bean
    public Binding interviewQuestionResultBinding(
            Queue coreInterviewQuestionResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreInterviewQuestionResultQueue)
                .to(careerExchange)
                .with(INTERVIEW_QUESTION_COMPLETED);
    }

    @Bean
    public Binding interviewSttResultBinding(
            Queue coreInterviewSttResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreInterviewSttResultQueue)
                .to(careerExchange)
                .with(INTERVIEW_STT_COMPLETED);
    }

    @Bean
    public Binding interviewEvaluationResultBinding(
            Queue coreInterviewEvaluationResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreInterviewEvaluationResultQueue)
                .to(careerExchange)
                .with(INTERVIEW_EVALUATION_COMPLETED);
    }

    @Bean
    public Binding interviewReportResultBinding(
            Queue coreInterviewReportResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(coreInterviewReportResultQueue)
                .to(careerExchange)
                .with(INTERVIEW_REPORT_COMPLETED);
    }

    @Bean
    public Binding dashboardInterviewResultBinding(
            Queue dashboardInterviewResultQueue,
            DirectExchange careerExchange) {

        return BindingBuilder
                .bind(dashboardInterviewResultQueue)
                .to(careerExchange)
                .with(INTERVIEW_RESULT);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}