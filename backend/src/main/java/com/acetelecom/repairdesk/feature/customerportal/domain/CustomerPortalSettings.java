package com.acetelecom.repairdesk.feature.customerportal.domain;

import java.util.UUID;

import org.hibernate.annotations.Filter;

import com.acetelecom.repairdesk.common.domain.BaseEntity;
import com.acetelecom.repairdesk.feature.company.CompanyAssignListener;
import com.acetelecom.repairdesk.feature.company.CompanyFilters;
import com.acetelecom.repairdesk.feature.company.CompanyScoped;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationEvent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One shop's customer-app switches. Every customer of that shop sees the same set. */
@Entity
@Table(name = "customer_portal_settings")
@EntityListeners(CompanyAssignListener.class)
@Filter(name = CompanyFilters.NAME, condition = CompanyFilters.CONDITION)
@Getter
@Setter
@NoArgsConstructor
public class CustomerPortalSettings extends BaseEntity implements CompanyScoped {

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "service_requests", nullable = false)
    private boolean serviceRequests = true;

    @Column(nullable = false)
    private boolean quotations = true;

    @Column(nullable = false)
    private boolean payments = false;

    @Column(nullable = false)
    private boolean feedback = true;

    @Column(name = "live_tracking", nullable = false)
    private boolean liveTracking = false;

    @Column(name = "job_status", nullable = false)
    private boolean jobStatus = true;

    @Column(name = "technician_details", nullable = false)
    private boolean technicianDetails = true;

    @Column(name = "service_history", nullable = false)
    private boolean serviceHistory = true;

    @Column(name = "amc_visible", nullable = false)
    private boolean amcVisible = true;

    @Column(name = "notify_request_confirmation", nullable = false)
    private boolean notifyRequestConfirmation = true;

    @Column(name = "notify_quotation_updates", nullable = false)
    private boolean notifyQuotationUpdates = true;

    @Column(name = "notify_appointment_confirmation", nullable = false)
    private boolean notifyAppointmentConfirmation = true;

    @Column(name = "notify_technician_on_the_way", nullable = false)
    private boolean notifyTechnicianOnTheWay = true;

    @Column(name = "notify_job_completion", nullable = false)
    private boolean notifyJobCompletion = true;

    @Column(name = "notify_invoice", nullable = false)
    private boolean notifyInvoice = true;

    @Column(name = "notify_amc_expiry", nullable = false)
    private boolean notifyAmcExpiry = true;

    @Column(name = "notify_feedback_request", nullable = false)
    private boolean notifyFeedbackRequest = true;

    /** Customer delivery for an event. Events outside this list keep their notification rule. */
    public boolean allowsCustomerNotice(NotificationEvent event) {
        return switch (event) {
            case REQUEST_RECEIVED -> notifyRequestConfirmation;
            case APPOINTMENT_SCHEDULED, APPOINTMENT_RESCHEDULED, APPOINTMENT_CANCELLED ->
                    notifyAppointmentConfirmation;
            case TECHNICIAN_ON_THE_WAY -> notifyTechnicianOnTheWay;
            case JOB_COMPLETED -> notifyJobCompletion;
            case AMC_EXPIRING -> notifyAmcExpiry;
            default -> true;
        };
    }
}
