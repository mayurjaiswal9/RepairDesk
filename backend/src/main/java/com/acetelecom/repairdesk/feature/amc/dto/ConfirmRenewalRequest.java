package com.acetelecom.repairdesk.feature.amc.dto;

import java.time.LocalDate;

public record ConfirmRenewalRequest(
        LocalDate startsOn,
        LocalDate endsOn,
        Integer visitsIncluded,
        Boolean labourCovered,
        Boolean partsCovered) {
}
