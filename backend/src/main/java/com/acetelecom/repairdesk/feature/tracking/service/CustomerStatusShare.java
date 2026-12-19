package com.acetelecom.repairdesk.feature.tracking.service;

import com.acetelecom.repairdesk.feature.job.domain.JobStatus;

/**
 * Which workshop steps a customer is allowed to see. Request steps such as
 * submitted, more information, declined, and cancelled are separate.
 */
final class CustomerStatusShare {

    static final String PREPARING = "Accepted — Being Prepared";
    static final String ASSIGNED = "Assigned to Technician";
    static final String SCHEDULED = "Appointment Scheduled";
    static final String CANCELLED = "Cancelled";

    private CustomerStatusShare() {
    }

    static String jobLabel(JobStatus status, boolean hasTechnician, boolean hasAppointment,
            boolean shareAssigned, boolean shareScheduled) {
        if (status == JobStatus.CANCELLED) {
            return CANCELLED;
        }
        if (shareScheduled && (status == JobStatus.SCHEDULED || hasAppointment)) {
            return SCHEDULED;
        }
        if (shareAssigned && (status == JobStatus.ASSIGNED || hasTechnician || hasAppointment
                || status == JobStatus.SCHEDULED)) {
            return ASSIGNED;
        }
        return PREPARING;
    }

    static boolean showJobEvent(String action, boolean shareAssigned, boolean shareScheduled) {
        return switch (action) {
            case "ASSIGNED" -> shareAssigned;
            case "APPOINTMENT_SCHEDULED", "APPOINTMENT_RESCHEDULED", "APPOINTMENT_CANCELLED" ->
                    shareScheduled;
            case "CANCELLED" -> true;
            default -> false;
        };
    }
}
