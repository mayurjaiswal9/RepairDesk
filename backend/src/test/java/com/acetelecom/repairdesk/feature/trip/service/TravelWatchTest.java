package com.acetelecom.repairdesk.feature.trip.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TravelWatchTest {

    @Test
    void noReminderBeforeThirtyMinutes() {
        assertEquals(0, TravelWatch.dueNudge(29, 0));
        assertFalse(TravelWatch.timedOut(29));
    }

    @Test
    void oneReminderForTheHighestMarkAlreadyReached() {
        assertEquals(30, TravelWatch.dueNudge(30, 0));
        assertEquals(60, TravelWatch.dueNudge(75, 0));
        assertEquals(0, TravelWatch.dueNudge(75, 60));
        assertEquals(90, TravelWatch.dueNudge(90, 60));
        assertEquals(120, TravelWatch.dueNudge(140, 90));
    }

    @Test
    void closesAtTwoAndAHalfHoursWithoutAnotherReminder() {
        assertFalse(TravelWatch.timedOut(149));
        assertTrue(TravelWatch.timedOut(150));
        assertEquals(120, TravelWatch.dueNudge(150, 90));
    }
}
