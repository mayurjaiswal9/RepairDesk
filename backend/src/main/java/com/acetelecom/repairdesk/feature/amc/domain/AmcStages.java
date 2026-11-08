package com.acetelecom.repairdesk.feature.amc.domain;

import java.time.LocalDate;

/** How a contract appears on the AMC desk. Dates are workshop dates in India. */
public final class AmcStages {

    public static final int EXPIRING_WINDOW_DAYS = 30;

    private AmcStages() {
    }

    public static AmcStage of(LocalDate today, LocalDate endsOn, AmcWorkflow workflow, boolean superseded) {
        if (superseded) {
            return AmcStage.RENEWED;
        }
        if (workflow == AmcWorkflow.ACCEPTED) {
            return AmcStage.ACCEPTED;
        }
        if (workflow == AmcWorkflow.QUOTED) {
            return AmcStage.QUOTED;
        }
        if (workflow == AmcWorkflow.RENEWAL_REQUESTED) {
            return AmcStage.RENEWAL_REQUESTED;
        }
        if (endsOn.isBefore(today)) {
            return AmcStage.LAPSED;
        }
        if (!endsOn.isAfter(today.plusDays(EXPIRING_WINDOW_DAYS))) {
            return AmcStage.EXPIRING;
        }
        return AmcStage.ACTIVE;
    }
}
