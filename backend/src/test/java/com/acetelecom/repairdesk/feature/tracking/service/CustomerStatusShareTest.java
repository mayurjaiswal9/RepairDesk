package com.acetelecom.repairdesk.feature.tracking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.acetelecom.repairdesk.feature.job.domain.JobStatus;

class CustomerStatusShareTest {

    @Test
    void bothSwitchesOffKeepsTheCustomerOnPreparing() {
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.ASSIGNED, true, false, false, false));
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.SCHEDULED, true, true, false, false));
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.IN_PROGRESS, true, false, false, false));
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.COMPLETED, true, true, false, false));
    }

    @Test
    void assignedSwitchShowsAssignmentAndNotTheAppointment() {
        assertEquals(CustomerStatusShare.ASSIGNED,
                CustomerStatusShare.jobLabel(JobStatus.ASSIGNED, true, false, true, false));
        assertEquals(CustomerStatusShare.ASSIGNED,
                CustomerStatusShare.jobLabel(JobStatus.SCHEDULED, true, true, true, false));
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.CREATED, false, false, true, false));
    }

    @Test
    void scheduledSwitchShowsTheAppointmentOnly() {
        assertEquals(CustomerStatusShare.SCHEDULED,
                CustomerStatusShare.jobLabel(JobStatus.SCHEDULED, true, true, false, true));
        assertEquals(CustomerStatusShare.SCHEDULED,
                CustomerStatusShare.jobLabel(JobStatus.IN_PROGRESS, true, true, true, true));
        assertEquals(CustomerStatusShare.PREPARING,
                CustomerStatusShare.jobLabel(JobStatus.ASSIGNED, true, false, false, true));
    }

    @Test
    void cancellationStaysVisible() {
        assertEquals(CustomerStatusShare.CANCELLED,
                CustomerStatusShare.jobLabel(JobStatus.CANCELLED, true, true, false, false));
        assertTrue(CustomerStatusShare.showJobEvent("CANCELLED", false, false));
    }

    @Test
    void timelineFollowsTheSameSwitches() {
        assertFalse(CustomerStatusShare.showJobEvent("ASSIGNED", false, false));
        assertTrue(CustomerStatusShare.showJobEvent("ASSIGNED", true, false));
        assertFalse(CustomerStatusShare.showJobEvent("APPOINTMENT_SCHEDULED", true, false));
        assertTrue(CustomerStatusShare.showJobEvent("APPOINTMENT_SCHEDULED", false, true));
        assertFalse(CustomerStatusShare.showJobEvent("STARTED", true, true));
        assertFalse(CustomerStatusShare.showJobEvent("COMPLETED", true, true));
    }
}
