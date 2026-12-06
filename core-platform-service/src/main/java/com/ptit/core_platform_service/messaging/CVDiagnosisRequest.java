
package com.ptit.core_platform_service.messaging;

import java.util.UUID;

public record CVDiagnosisRequest(
        UUID diagnosisId,
        UUID cvId,
        UUID jdId,
        String structuredCv,
        String structuredJd) {
}
