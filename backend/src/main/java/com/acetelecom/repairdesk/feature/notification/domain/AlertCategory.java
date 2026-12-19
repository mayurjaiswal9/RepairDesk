package com.acetelecom.repairdesk.feature.notification.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Phone and SMS choices an admin or staff member makes for their own account.
 * Customers and technicians are not in this list.
 */
public enum AlertCategory {

    REQUEST_BY_CUSTOMER(
            "Request created by a customer",
            "A customer submits a repair request."),
    REQUEST_BY_STAFF(
            "Request created by staff",
            "Staff or an admin creates a repair request."),
    JOB_ASSIGNED(
            "Job assigned to a technician",
            "A job is assigned to a technician."),
    JOB_UPDATES(
            "Job updates by a technician",
            "A technician starts travel, finishes the repair, or a trip is closed after 2.5 hours."),
    CUSTOMER_RELATED(
            "Customer related",
            "A customer asks to renew maintenance, asks for a change, or accepts a renewal."),
    QUOTATION(
            "Quotation requested",
            "A customer asks for a quotation.");

    private final String label;
    private final String description;

    AlertCategory(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }

    public static Optional<AlertCategory> find(String key) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values()).filter(category -> category.name().equals(key)).findFirst();
    }

    /** Which personal switch applies to this event, if any. */
    public static AlertCategory of(NotificationEvent event, boolean staffCreated) {
        if (event == null) {
            return null;
        }
        return switch (event) {
            case REQUEST_SUBMITTED -> staffCreated ? REQUEST_BY_STAFF : REQUEST_BY_CUSTOMER;
            case JOB_ASSIGNED -> JOB_ASSIGNED;
            case TECHNICIAN_ON_THE_WAY, JOB_COMPLETED, TRAVEL_ENDED -> JOB_UPDATES;
            case AMC_RENEWAL_REQUESTED, AMC_RENEWAL_CHANGE, AMC_RENEWAL_ACCEPTED -> CUSTOMER_RELATED;
            case QUOTATION_SUBMITTED -> QUOTATION;
            default -> null;
        };
    }
}
