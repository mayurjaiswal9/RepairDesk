package com.acetelecom.repairdesk.feature.tracking.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.audit.repository.AuditEventRepository;
import com.acetelecom.repairdesk.feature.audit.service.AuditService;
import com.acetelecom.repairdesk.feature.job.domain.Job;
import com.acetelecom.repairdesk.feature.job.repository.JobRepository;
import com.acetelecom.repairdesk.feature.request.domain.RepairRequest;
import com.acetelecom.repairdesk.feature.request.domain.RequestStatus;
import com.acetelecom.repairdesk.feature.request.repository.RepairRequestRepository;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService;
import com.acetelecom.repairdesk.feature.location.domain.ServiceLocation;
import com.acetelecom.repairdesk.feature.tracking.dto.CustomerLiveTrack;
import com.acetelecom.repairdesk.feature.tracking.dto.RepairDetail;
import com.acetelecom.repairdesk.feature.tracking.dto.RepairListItem;
import com.acetelecom.repairdesk.feature.trip.domain.JobTrip;
import com.acetelecom.repairdesk.feature.trip.domain.TripStatus;
import com.acetelecom.repairdesk.feature.trip.repository.JobTripRepository;
import com.acetelecom.repairdesk.feature.trip.service.TripViews;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;

@Service
@Transactional(readOnly = true)
public class TrackingService {

    // Customer-friendly status labels (spec: repair-status-tracking.md)
    private static final Map<String, String> REQUEST_LABELS = Map.of(
            "PENDING_REVIEW", "Submitted — Under Review",
            "INFORMATION_REQUIRED", "More Information Needed",
            "APPROVED", "Accepted — Being Prepared",
            "REJECTED", "Not Accepted",
            "CANCELLED", "Cancelled");

    private static final Map<String, String> JOB_LABELS = Map.of(
            "CREATED", "Accepted — Being Prepared",
            "ASSIGNED", "Assigned to Technician",
            "SCHEDULED", "Appointment Scheduled",
            "IN_PROGRESS", "Repair In Progress",
            "AWAITING_PARTS", "Waiting for Parts",
            "COMPLETED", "Repair Completed",
            "CANCELLED", "Cancelled");

    private final RepairRequestRepository requestRepo;
    private final JobRepository jobRepo;
    private final AuditEventRepository auditRepo;
    private final AuditService auditService;
    private final JobTripRepository trips;
    private final TripViews tripViews;
    private final UserRepository users;
    private final CustomerPortalService portal;

    public TrackingService(RepairRequestRepository requestRepo, JobRepository jobRepo,
            AuditEventRepository auditRepo, AuditService auditService,
            JobTripRepository trips, TripViews tripViews, UserRepository users,
            CustomerPortalService portal) {
        this.requestRepo = requestRepo;
        this.jobRepo = jobRepo;
        this.auditRepo = auditRepo;
        this.auditService = auditService;
        this.trips = trips;
        this.tripViews = tripViews;
        this.users = users;
        this.portal = portal;
    }

    public List<RepairListItem> list(UUID customerId) {
        List<RepairRequest> requests = requestRepo
                .findAllByCustomerIdOrderByUpdatedAtDescCreatedAtDesc(customerId,
                        Pageable.unpaged())
                .getContent();

        CustomerPortalSettings shop = portal.current();
        List<RepairListItem> items = new ArrayList<>();
        for (RepairRequest req : requests) {
            Shown shown = resolveLabel(req, shop);
            items.add(new RepairListItem(
                    req.getReferenceNumber(),
                    req.getDeviceCategory().getName(),
                    shown.label(),
                    req.getSubmittedAt(),
                    req.getUpdatedAt(),
                    shown.show()));
        }
        // Sort newest-updated first; guard against null updatedAt on brand-new records.
        items.sort(Comparator.comparing(RepairListItem::updatedAt,
                Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
        return items;
    }

    public RepairDetail detail(String referenceNumber, UUID customerId) {
        RepairRequest req = requestRepo.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Repair not found"));

        if (!req.getCustomer().getId().equals(customerId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Access denied");
        }

        CustomerPortalSettings shop = portal.current();
        Shown shown = resolveLabel(req, shop);
        RepairDetail.AppointmentInfo appointment = null;

        var jobOpt = jobRepo.findByRequestId(req.getId());
        String technicianName = null;
        if (shop.isTechnicianDetails()) {
            technicianName = jobOpt
                    .map(job -> job.getAssignedTechnician())
                    .map(person -> person.getName())
                    .filter(name -> name != null && !name.isBlank())
                    .orElse(null);
        }

        List<RepairDetail.StatusHistoryItem> history = new ArrayList<>();
        history.addAll(
                auditRepo.findByEntityTypeAndEntityIdOrderByCreatedAtAsc("REQUEST", req.getId())
                        .stream()
                        .map(e -> new RepairDetail.StatusHistoryItem(
                                e.getAction(), null, e.getCreatedAt()))
                        .toList());
        jobOpt.ifPresent(job ->
                history.addAll(
                        auditRepo.findByEntityTypeAndEntityIdOrderByCreatedAtAsc("JOB", job.getId())
                                .stream()
                                .filter(e -> showJobEvent(e.getAction(), shop.isJobStatus()))
                                .map(e -> new RepairDetail.StatusHistoryItem(
                                        e.getAction(), null, e.getCreatedAt()))
                                .toList()));
        history.sort(Comparator.comparing(RepairDetail.StatusHistoryItem::occurredAt));

        return new RepairDetail(
                req.getId(),
                req.getReferenceNumber(),
                req.getDeviceCategory().getName(),
                req.getDeviceBrand(),
                req.getDeviceModel(),
                req.getIssueDescription(),
                shown.label(),
                req.getStatus() == RequestStatus.INFORMATION_REQUIRED,
                appointment,
                req.getStatus() == RequestStatus.REJECTED ? req.getCustomerFacingMessage() : null,
                req.getStatus() == RequestStatus.INFORMATION_REQUIRED
                        ? req.getInfoRequestedMessage() : null,
                history,
                req.getSubmittedAt(),
                req.getUpdatedAt(),
                shown.show(),
                technicianName);
    }

    /**
     * The technician's current ride to this customer's job. Empty unless a trip
     * to that job is still travelling, so a finished visit does not stay on the map.
     */
    public CustomerLiveTrack liveTrack(String referenceNumber, UUID customerId) {
        RepairRequest req = requestRepo.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Repair not found"));
        if (!req.getCustomer().getId().equals(customerId)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Access denied");
        }
        CustomerPortalSettings shop = portal.current();
        if (!shop.isLiveTracking()) {
            return CustomerLiveTrack.idle();
        }
        var jobOpt = jobRepo.findByRequestId(req.getId());
        if (jobOpt.isEmpty()) {
            return CustomerLiveTrack.idle();
        }
        Job job = jobOpt.get();
        List<JobTrip> active = trips.findByJobIdAndStatus(job.getId(), TripStatus.ACTIVE);
        if (active.isEmpty()) {
            return CustomerLiveTrack.idle();
        }
        JobTrip trip = active.get(0);
        List<double[]> route = tripViews.route(trip);
        Double latitude = null;
        Double longitude = null;
        if (!route.isEmpty()) {
            double[] latest = route.get(route.size() - 1);
            latitude = latest[0];
            longitude = latest[1];
        } else if (trip.hasStartFix()) {
            latitude = trip.getStartLat();
            longitude = trip.getStartLng();
        }
        ServiceLocation pin = job.getServiceLocation();
        String name = shop.isTechnicianDetails()
                ? TripViews.displayName(users.findById(trip.getTechnicianId()).orElse(null))
                : null;
        return new CustomerLiveTrack(
                true,
                name,
                latitude,
                longitude,
                pin == null ? null : pin.getLatitude(),
                pin == null ? null : pin.getLongitude(),
                route);
    }

    /** Customer responds to an info request — re-queues the request for review. */
    @Transactional
    public void provideInfo(String referenceNumber, String message, AuthenticatedUser actor) {
        RepairRequest req = requestRepo.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Repair not found"));

        if (!req.getCustomer().getId().equals(actor.id())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Access denied");
        }
        if (req.getStatus() != RequestStatus.INFORMATION_REQUIRED) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "This request is not awaiting additional information");
        }

        req.setCustomerInfoResponse(message);
        req.setStatus(RequestStatus.PENDING_REVIEW);
        requestRepo.save(req);

        auditService.record(actor, "REQUEST", req.getId(), "INFO_PROVIDED", message);
    }

    private Shown resolveLabel(RepairRequest req, CustomerPortalSettings shop) {
        if (req.getStatus() != RequestStatus.APPROVED) {
            return new Shown(
                    REQUEST_LABELS.getOrDefault(req.getStatus().name(), req.getStatus().name()),
                    true);
        }
        if (!shop.isJobStatus()) {
            return new Shown("Request received", false);
        }
        return jobRepo.findByRequestId(req.getId())
                .map(job -> new Shown(
                        JOB_LABELS.getOrDefault(job.getStatus().name(), REQUEST_LABELS.get("APPROVED")),
                        true))
                .orElse(new Shown(REQUEST_LABELS.get("APPROVED"), true));
    }

    private static boolean showJobEvent(String action, boolean jobStatus) {
        if ("CANCELLED".equals(action)) {
            return true;
        }
        if (!jobStatus) {
            return false;
        }
        return switch (action) {
            case "CREATED", "ASSIGNED", "APPOINTMENT_SCHEDULED", "APPOINTMENT_RESCHEDULED",
                    "APPOINTMENT_CANCELLED", "STARTED", "AWAITING_PARTS", "RESUMED", "COMPLETED" -> true;
            default -> false;
        };
    }

    private record Shown(String label, boolean show) {
    }
}
