package com.acetelecom.repairdesk.feature.tracking.dto;

import java.time.Instant;

/** One completed visit on the customer service-history list. */
public record ServiceHistoryItem(
        String referenceNumber,
        String deviceType,
        String summary,
        String technicianName,
        String status,
        Instant completedAt) {
}
