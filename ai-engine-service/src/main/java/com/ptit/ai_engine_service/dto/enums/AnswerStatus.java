package com.ptit.ai_engine_service.dto.enums;

public enum AnswerStatus {
    TRANSCRIBING,
    STT_FAILED,
    WAITING_CONFIRM,
    SUBMITTED,
    EVALUATED,
    EVALUATION_FAILED,
    SKIPPED
}
