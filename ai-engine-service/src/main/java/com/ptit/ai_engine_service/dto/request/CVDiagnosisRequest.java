
package com.ptit.ai_engine_service.dto.request;

import java.util.UUID;

public record CVDiagnosisRequest(
        UUID diagnosisId,
        UUID cvId,
        UUID jdId,
        String structuredCv,
        String structuredJd) {
}
