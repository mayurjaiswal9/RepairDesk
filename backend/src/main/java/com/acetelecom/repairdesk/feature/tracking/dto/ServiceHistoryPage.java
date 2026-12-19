package com.acetelecom.repairdesk.feature.tracking.dto;

import java.util.List;

public record ServiceHistoryPage(
        List<ServiceHistoryItem> items,
        int page,
        int size,
        long total,
        boolean hasNext) {
}
