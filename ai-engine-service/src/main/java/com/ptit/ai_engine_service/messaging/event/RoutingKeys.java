package com.ptit.ai_engine_service.messaging.event;

public final class RoutingKeys {

    private RoutingKeys() {
    }

    // Core -> AI Engine
    public static final String CV_PREPROCESSING_REQUEST = "cv.preprocessing.request";

    public static final String JD_PREPROCESSING_REQUEST = "jd.preprocessing.request";

    public static final String CV_ANALYSIS_REQUEST = "cv.analysis.request";

    public static final String INTERVIEW_QUESTION_REQUEST = "interview.question.request";

    public static final String INTERVIEW_STT_REQUEST = "interview.stt.request";

    public static final String INTERVIEW_EVALUATION_REQUEST = "interview.evaluation.request";

    public static final String INTERVIEW_REPORT_REQUEST = "interview.report.request";

    // AI Engine -> Core
    public static final String CV_PREPROCESSING_COMPLETED = "cv.preprocessing.completed";

    public static final String JD_PREPROCESSING_COMPLETED = "jd.preprocessing.completed";

    public static final String CV_ANALYSIS_COMPLETED = "cv.analysis.completed";

    public static final String INTERVIEW_QUESTION_COMPLETED = "interview.question.completed";

    public static final String INTERVIEW_STT_COMPLETED = "interview.stt.completed";

    public static final String INTERVIEW_EVALUATION_COMPLETED = "interview.evaluation.completed";

    public static final String INTERVIEW_REPORT_COMPLETED = "interview.report.completed";
}