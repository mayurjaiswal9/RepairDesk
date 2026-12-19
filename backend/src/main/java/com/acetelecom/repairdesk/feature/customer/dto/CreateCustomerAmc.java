package com.acetelecom.repairdesk.feature.customer.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Optional contract saved in the same step as the customer account. */
public record CreateCustomerAmc(
        @NotBlank @Size(max = 300) String site,
        @NotBlank @Size(max = 4000) String equipment,
        @NotNull LocalDate startsOn,
        @NotNull LocalDate endsOn,
        @NotNull @Min(0) @Max(366) Integer visitsIncluded,
        @Min(0) Integer visitsUsed,
        @NotNull Boolean labourCovered,
        @NotNull Boolean partsCovered) {
}
