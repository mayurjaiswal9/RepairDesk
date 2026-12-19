package com.acetelecom.repairdesk.feature.customerportal.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationDeviceType;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationRequest;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService.PortalUpdate;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService.QuotationListItem;
import com.acetelecom.repairdesk.security.CurrentUser;

@RestController
public class CustomerPortalController {

    private final CustomerPortalService portal;
    private final CurrentUser currentUser;

    public CustomerPortalController(CustomerPortalService portal, CurrentUser currentUser) {
        this.portal = portal;
        this.currentUser = currentUser;
    }

    @GetMapping("/settings/customer-portal")
    @Secured("ROLE_ADMIN")
    public PortalResponse adminGet() {
        return PortalResponse.from(portal.current(), portal.deviceTypes());
    }

    @PutMapping("/settings/customer-portal")
    @Secured("ROLE_ADMIN")
    public PortalResponse adminSave(@RequestBody PortalUpdate body) {
        return PortalResponse.from(portal.update(body), portal.deviceTypes());
    }

    @PostMapping("/settings/customer-portal/device-types")
    @Secured("ROLE_ADMIN")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceTypeResponse addType(@RequestBody NameRequest body) {
        return DeviceTypeResponse.from(portal.addDeviceType(body.name()));
    }

    @PutMapping("/settings/customer-portal/device-types/{id}")
    @Secured("ROLE_ADMIN")
    public DeviceTypeResponse renameType(@PathVariable UUID id, @RequestBody NameRequest body) {
        return DeviceTypeResponse.from(portal.renameDeviceType(id, body.name()));
    }

    @DeleteMapping("/settings/customer-portal/device-types/{id}")
    @Secured("ROLE_ADMIN")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeType(@PathVariable UUID id) {
        portal.removeDeviceType(id);
    }

    @GetMapping("/quotations")
    @Secured({ "ROLE_ADMIN", "ROLE_STAFF" })
    public List<QuotationListItem> list() {
        return portal.list();
    }

    @GetMapping("/me/portal")
    @Secured("ROLE_CUSTOMER")
    public CustomerFeatures me() {
        return CustomerFeatures.from(portal.current());
    }

    @GetMapping("/me/quotation-device-types")
    @Secured("ROLE_CUSTOMER")
    public List<DeviceTypeResponse> myTypes() {
        portal.requireQuotations();
        return portal.deviceTypes().stream().map(DeviceTypeResponse::from).toList();
    }

    @PostMapping("/me/quotations")
    @Secured("ROLE_CUSTOMER")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmittedQuotation submit(@RequestBody SubmitQuotation body) {
        QuotationRequest saved = portal.submit(body.deviceTypeId(), body.details(), currentUser.get());
        return new SubmittedQuotation(
                saved.getReferenceNumber(),
                "Your quotation request has been submitted successfully. Our team will review your request and contact you shortly.");
    }

    public record NameRequest(String name) {
    }

    public record SubmitQuotation(UUID deviceTypeId, String details) {
    }

    public record SubmittedQuotation(String referenceNumber, String message) {
    }

    public record DeviceTypeResponse(UUID id, String name) {
        static DeviceTypeResponse from(QuotationDeviceType row) {
            return new DeviceTypeResponse(row.getId(), row.getName());
        }
    }

    public record CustomerFeatures(
            boolean serviceRequests,
            boolean quotations,
            boolean payments,
            boolean feedback,
            boolean liveTracking,
            boolean jobStatus,
            boolean technicianDetails,
            boolean serviceHistory,
            boolean amc) {
        static CustomerFeatures from(CustomerPortalSettings row) {
            return new CustomerFeatures(
                    row.isServiceRequests(),
                    row.isQuotations(),
                    row.isPayments(),
                    row.isFeedback(),
                    row.isLiveTracking(),
                    row.isJobStatus(),
                    row.isTechnicianDetails(),
                    row.isServiceHistory(),
                    row.isAmcVisible());
        }
    }

    public record PortalResponse(
            boolean serviceRequests,
            boolean quotations,
            boolean payments,
            boolean feedback,
            boolean liveTracking,
            boolean jobStatus,
            boolean technicianDetails,
            boolean serviceHistory,
            boolean amcVisible,
            boolean notifyRequestConfirmation,
            boolean notifyQuotationUpdates,
            boolean notifyAppointmentConfirmation,
            boolean notifyTechnicianOnTheWay,
            boolean notifyJobCompletion,
            boolean notifyInvoice,
            boolean notifyAmcExpiry,
            boolean notifyFeedbackRequest,
            List<DeviceTypeResponse> deviceTypes) {
        static PortalResponse from(CustomerPortalSettings row, List<QuotationDeviceType> types) {
            return new PortalResponse(
                    row.isServiceRequests(),
                    row.isQuotations(),
                    row.isPayments(),
                    row.isFeedback(),
                    row.isLiveTracking(),
                    row.isJobStatus(),
                    row.isTechnicianDetails(),
                    row.isServiceHistory(),
                    row.isAmcVisible(),
                    row.isNotifyRequestConfirmation(),
                    row.isNotifyQuotationUpdates(),
                    row.isNotifyAppointmentConfirmation(),
                    row.isNotifyTechnicianOnTheWay(),
                    row.isNotifyJobCompletion(),
                    row.isNotifyInvoice(),
                    row.isNotifyAmcExpiry(),
                    row.isNotifyFeedbackRequest(),
                    types.stream().map(DeviceTypeResponse::from).toList());
        }
    }
}
