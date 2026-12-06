
package com.ptit.core_platform_service.messaging.event;

import com.ptit.core_platform_service.messaging.CVDiagnosisRequest;

/**
 * Event được phát khi Core Platform tạo yêu cầu CV Diagnosis.
 * Event chỉ được xử lý sau khi transaction commit thành công.
 */
public record CVDiagnosisRequestedEvent(
        CVDiagnosisRequest request) {
}
