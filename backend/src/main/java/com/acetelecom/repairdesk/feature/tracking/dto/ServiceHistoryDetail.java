package com.acetelecom.repairdesk.feature.tracking.dto;

import java.time.Instant;
import java.util.UUID;

/** A completed visit. No invoice, report file, internal notes, or technician photos. */
public record ServiceHistoryDetail(
        String referenceNumber,
        String deviceType,
        String deviceBrand,
        String deviceModel,
        String issueDescription,
        String resolutionSummary,
        String technicianName,
        Instant completedAt,
        UUID requestId) {
}
