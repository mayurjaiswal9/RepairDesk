package com.acetelecom.repairdesk.feature.trip.service;

/**
 * When a running trip should be nudged, and when it should be closed.
 * Reminders are 30, 60, 90, and 120 minutes. The trip closes at 2.5 hours.
 */
final class TravelWatch {

    static final int TIMEOUT_MINUTES = 150;
    static final int[] NUDGE_MINUTES = { 30, 60, 90, 120 };

    private TravelWatch() {
    }

    static boolean timedOut(long ageMinutes) {
        return ageMinutes >= TIMEOUT_MINUTES;
    }

    /** The reminder due now, or 0 when this trip has already been asked for that mark. */
    static int dueNudge(long ageMinutes, int alreadySent) {
        int due = 0;
        for (int mark : NUDGE_MINUTES) {
            if (ageMinutes >= mark && mark > alreadySent) {
                due = mark;
            }
        }
        return due;
    }
}
