package com.ptit.core_platform_service.messaging;

import java.util.UUID;

/**
 * Câu trả lời mẫu cho câu không được chấm (bỏ qua hoặc lỗi), UC03 A2.
 */
public record SuggestedAnswerItem(
                UUID questionId,
                String suggestedAnswer) {
}