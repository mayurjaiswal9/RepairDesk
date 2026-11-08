package com.acetelecom.repairdesk.feature.amc.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class AmcStagesTest {

    private final LocalDate today = LocalDate.of(2026, 11, 7);

    @Test
    void activeUntilTheThirtyDayWindow() {
        assertEquals(AmcStage.ACTIVE,
                AmcStages.of(today, today.plusDays(31), AmcWorkflow.NONE, false));
    }

    @Test
    void expiringOnTheThirtiethDayAndOnTheEndDate() {
        assertEquals(AmcStage.EXPIRING,
                AmcStages.of(today, today.plusDays(30), AmcWorkflow.NONE, false));
        assertEquals(AmcStage.EXPIRING,
                AmcStages.of(today, today, AmcWorkflow.NONE, false));
    }

    @Test
    void lapsedAfterTheEndDateWhenNobodyApplied() {
        assertEquals(AmcStage.LAPSED,
                AmcStages.of(today, today.minusDays(1), AmcWorkflow.NONE, false));
    }

    @Test
    void renewalProgressStaysVisibleAfterTheEndDate() {
        assertEquals(AmcStage.RENEWAL_REQUESTED,
                AmcStages.of(today, today.minusDays(1), AmcWorkflow.RENEWAL_REQUESTED, false));
        assertEquals(AmcStage.QUOTED,
                AmcStages.of(today, today.plusDays(10), AmcWorkflow.QUOTED, false));
        assertEquals(AmcStage.ACCEPTED,
                AmcStages.of(today, today.plusDays(10), AmcWorkflow.ACCEPTED, false));
    }

    @Test
    void aReplacedTermIsRenewed() {
        assertEquals(AmcStage.RENEWED,
                AmcStages.of(today, today.plusDays(10), AmcWorkflow.ACCEPTED, true));
    }
}
