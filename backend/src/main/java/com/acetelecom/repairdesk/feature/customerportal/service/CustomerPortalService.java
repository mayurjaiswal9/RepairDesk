package com.acetelecom.repairdesk.feature.customerportal.service;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationDeviceType;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationRequest;
import com.acetelecom.repairdesk.feature.customerportal.repository.CustomerPortalSettingsRepository;
import com.acetelecom.repairdesk.feature.customerportal.repository.QuotationDeviceTypeRepository;
import com.acetelecom.repairdesk.feature.customerportal.repository.QuotationRequestRepository;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationEvent;
import com.acetelecom.repairdesk.feature.notification.service.NotificationContext;
import com.acetelecom.repairdesk.feature.notification.service.NotificationDispatcher;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;

@Service
@Transactional(readOnly = true)
public class CustomerPortalService {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final int NAME_LIMIT = 80;
    private static final int DETAILS_LIMIT = 2000;

    private final CustomerPortalSettingsRepository settings;
    private final QuotationDeviceTypeRepository deviceTypes;
    private final QuotationRequestRepository requests;
    private final UserRepository users;
    private final NotificationDispatcher notifications;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate newWrites;

    public CustomerPortalService(CustomerPortalSettingsRepository settings,
            QuotationDeviceTypeRepository deviceTypes, QuotationRequestRepository requests,
            UserRepository users, NotificationDispatcher notifications, JdbcTemplate jdbc,
            PlatformTransactionManager transactions) {
        this.settings = settings;
        this.deviceTypes = deviceTypes;
        this.requests = requests;
        this.users = users;
        this.notifications = notifications;
        this.jdbc = jdbc;
        this.newWrites = new TransactionTemplate(transactions);
        this.newWrites.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public CustomerPortalSettings current() {
        UUID companyId = CompanyContext.get();
        if (companyId == null) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Shop context is missing");
        }
        return settings.findByCompanyId(companyId).orElseGet(() -> createDefaults(companyId));
    }

    public CustomerPortalSettings forCompany(UUID companyId) {
        if (companyId == null) {
            return new CustomerPortalSettings();
        }
        return settings.findByCompanyId(companyId).orElseGet(CustomerPortalSettings::new);
    }

    @Transactional
    public CustomerPortalSettings update(PortalUpdate update) {
        CustomerPortalSettings row = current();
        row.setServiceRequests(update.serviceRequests());
        row.setQuotations(update.quotations());
        row.setPayments(update.payments());
        row.setFeedback(update.feedback());
        row.setLiveTracking(update.liveTracking());
        row.setJobStatus(update.jobStatus());
        row.setTechnicianDetails(update.technicianDetails());
        row.setServiceHistory(update.serviceHistory());
        row.setAmcVisible(update.amcVisible());
        row.setNotifyRequestConfirmation(update.notifyRequestConfirmation());
        row.setNotifyQuotationUpdates(update.notifyQuotationUpdates());
        row.setNotifyAppointmentConfirmation(update.notifyAppointmentConfirmation());
        row.setNotifyTechnicianOnTheWay(update.notifyTechnicianOnTheWay());
        row.setNotifyJobCompletion(update.notifyJobCompletion());
        row.setNotifyInvoice(update.notifyInvoice());
        row.setNotifyAmcExpiry(update.notifyAmcExpiry());
        row.setNotifyFeedbackRequest(update.notifyFeedbackRequest());
        row.setUpdatedAt(Instant.now());
        return settings.save(row);
    }

    public void requireServiceRequests() {
        if (!current().isServiceRequests()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "This shop is not taking customer service requests");
        }
    }

    public void requireQuotations() {
        if (!current().isQuotations()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Quotation requests are turned off for this shop");
        }
    }

    public List<QuotationDeviceType> deviceTypes() {
        return deviceTypes.findAllByOrderByNameAsc();
    }

    @Transactional
    public QuotationDeviceType addDeviceType(String rawName) {
        String name = cleanName(rawName);
        UUID companyId = CompanyContext.get();
        if (companyId == null) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Shop context is missing");
        }
        if (deviceTypes.findByCompanyIdAndNameIgnoreCase(companyId, name).isPresent()) {
            throw new ApiException(ErrorCode.CONFLICT, "That device type already exists");
        }
        QuotationDeviceType row = new QuotationDeviceType();
        row.setName(name);
        row.setUpdatedAt(Instant.now());
        return deviceTypes.save(row);
    }

    @Transactional
    public QuotationDeviceType renameDeviceType(UUID id, String rawName) {
        String name = cleanName(rawName);
        QuotationDeviceType row = requireType(id);
        deviceTypes.findByCompanyIdAndNameIgnoreCase(row.getCompanyId(), name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new ApiException(ErrorCode.CONFLICT, "That device type already exists");
                });
        row.setName(name);
        row.setUpdatedAt(Instant.now());
        return deviceTypes.save(row);
    }

    @Transactional
    public void removeDeviceType(UUID id) {
        QuotationDeviceType row = requireType(id);
        if (requests.countByDeviceTypeId(row.getId()) > 0) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "This device type is used by a quotation request and cannot be removed");
        }
        deviceTypes.delete(row);
    }

    @Transactional
    public QuotationRequest submit(UUID deviceTypeId, String details, AuthenticatedUser actor) {
        requireQuotations();
        if (actor == null || !"CUSTOMER".equals(actor.role())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Only a customer can submit a quotation request");
        }
        QuotationDeviceType type = requireType(deviceTypeId);
        String note = details == null ? "" : details.trim();
        if (note.length() > DETAILS_LIMIT) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Additional details are too long");
        }
        QuotationRequest row = new QuotationRequest();
        row.setCustomerId(actor.id());
        row.setDeviceTypeId(type.getId());
        row.setDeviceTypeName(type.getName());
        row.setDetails(note.isEmpty() ? null : note);
        row.setReferenceNumber(nextReference());
        row.setUpdatedAt(Instant.now());
        QuotationRequest saved = requests.save(row);
        notifications.publish(NotificationEvent.QUOTATION_SUBMITTED, NotificationContext.create()
                .customer(actor.id())
                .reference(saved.getReferenceNumber())
                .quotation(saved.getId()));
        return saved;
    }

    public List<QuotationListItem> list() {
        return requests.findAllByOrderByCreatedAtDesc().stream()
                .map(row -> new QuotationListItem(
                        row.getId(),
                        row.getReferenceNumber(),
                        customerName(row.getCustomerId()),
                        row.getDeviceTypeName(),
                        row.getDetails(),
                        row.getStatus(),
                        row.getCreatedAt()))
                .toList();
    }

    private String customerName(UUID customerId) {
        return users.findById(customerId)
                .map(user -> {
                    String name = user.getName();
                    return name == null || name.isBlank() ? user.getUsername() : name;
                })
                .orElse("Customer");
    }

    private QuotationDeviceType requireType(UUID id) {
        QuotationDeviceType row = deviceTypes.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Device type not found"));
        CompanyContext.requireSame(row.getCompanyId(), "Device type not found");
        return row;
    }

    private String cleanName(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty() || name.length() > NAME_LIMIT) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Enter a device type name");
        }
        return name;
    }

    private CustomerPortalSettings createDefaults(UUID companyId) {
        return newWrites.execute(status -> {
            CustomerPortalSettings row = new CustomerPortalSettings();
            row.setCompanyId(companyId);
            row.setUpdatedAt(Instant.now());
            return settings.save(row);
        });
    }

    private String nextReference() {
        Long seq = jdbc.queryForObject("SELECT nextval('quotation_reference_seq')", Long.class);
        int year = java.time.LocalDate.now(INDIA).getYear();
        return String.format("QR-%d%06d", year, seq == null ? 1 : seq);
    }

    public record PortalUpdate(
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
            boolean notifyFeedbackRequest) {
    }

    public record QuotationListItem(
            UUID id,
            String referenceNumber,
            String customerName,
            String deviceType,
            String details,
            String status,
            Instant submittedAt) {
    }
}
