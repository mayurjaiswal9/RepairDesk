package com.acetelecom.repairdesk.feature.job.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * One warning for open jobs older than five India days.
 * {@code days} stays empty so older apps do not print a row per day.
 */
public record OpenJobCarryoverResponse(
        List<Day> days,
        long count,
        int olderThanDays,
        LocalDate through) {

    public OpenJobCarryoverResponse {
        days = days == null ? List.of() : List.copyOf(days);
    }

    public record Day(LocalDate date, long count) {
    }
}
