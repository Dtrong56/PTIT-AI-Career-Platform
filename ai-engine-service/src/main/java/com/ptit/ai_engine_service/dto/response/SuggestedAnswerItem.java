package com.ptit.ai_engine_service.dto.response;

import java.util.UUID;

/**
 * Câu trả lời mẫu cho câu không được chấm (bỏ qua hoặc lỗi), UC03 A2.
 */
public record SuggestedAnswerItem(
                UUID questionId,
                String suggestedAnswer) {
}