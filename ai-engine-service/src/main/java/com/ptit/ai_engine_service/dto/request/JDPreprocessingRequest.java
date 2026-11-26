
package com.ptit.ai_engine_service.dto.request;

import java.util.UUID;

public record JDPreprocessingRequest(
        UUID jdId,
        String rawContent) {
}
