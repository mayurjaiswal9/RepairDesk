package com.acetelecom.repairdesk.feature.amc.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AmcContractResponse(
        UUID id,
        String referenceNumber,
        UUID customerId,
        String customerName,
        String site,
        String equipment,
        LocalDate startsOn,
        LocalDate endsOn,
        int visitsIncluded,
        int visitsUsed,
        boolean labourCovered,
        boolean partsCovered,
        String stage,
        String stageLabel,
        String renewalNote,
        Instant renewalRequestedAt,
        UUID previousContractId,
        UUID supersededById) {
}
