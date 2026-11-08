package com.acetelecom.repairdesk.feature.amc.dto;

import java.time.LocalDate;
import java.util.UUID;

public record SaveAmcContractRequest(
        UUID customerId,
        String site,
        String equipment,
        LocalDate startsOn,
        LocalDate endsOn,
        Integer visitsIncluded,
        Integer visitsUsed,
        Boolean labourCovered,
        Boolean partsCovered) {
}
