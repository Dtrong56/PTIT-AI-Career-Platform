
package com.ptit.core_platform_service.dto.diagnosis;

import java.util.UUID;

public record CreateCVDiagnosisRequest(
        UUID cvId,
        UUID jdId) {
}
