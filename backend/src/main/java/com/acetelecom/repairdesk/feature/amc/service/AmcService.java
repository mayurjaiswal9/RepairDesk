package com.acetelecom.repairdesk.feature.amc.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService;
import com.acetelecom.repairdesk.feature.amc.domain.AmcContract;
import com.acetelecom.repairdesk.feature.amc.domain.AmcReminder;
import com.acetelecom.repairdesk.feature.amc.domain.AmcStage;
import com.acetelecom.repairdesk.feature.amc.domain.AmcStages;
import com.acetelecom.repairdesk.feature.amc.domain.AmcWorkflow;
import com.acetelecom.repairdesk.feature.amc.dto.AmcContractResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcListResponse;
import com.acetelecom.repairdesk.feature.amc.dto.AmcNoteRequest;
import com.acetelecom.repairdesk.feature.amc.dto.ConfirmRenewalRequest;
import com.acetelecom.repairdesk.feature.amc.dto.SaveAmcContractRequest;
import com.acetelecom.repairdesk.feature.amc.repository.AmcContractRepository;
import com.acetelecom.repairdesk.feature.amc.repository.AmcReminderRepository;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationEvent;
import com.acetelecom.repairdesk.feature.notification.service.NotificationContext;
import com.acetelecom.repairdesk.feature.notification.service.NotificationDispatcher;
import com.acetelecom.repairdesk.feature.settings.service.SettingsService;
import com.acetelecom.repairdesk.feature.user.domain.AccountStatus;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;

@Service
@Transactional(readOnly = true)
public class AmcService {

    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final Set<Integer> REMINDER_DAYS = Set.of(30, 15, 7, 0);

    private final AmcContractRepository contracts;
    private final AmcReminderRepository reminders;
    private final UserRepository users;
    private final SettingsService settings;
    private final NotificationDispatcher notifications;
    private final JdbcTemplate jdbc;
    private final CustomerPortalService portal;

    public AmcService(AmcContractRepository contracts, AmcReminderRepository reminders, UserRepository users,
            SettingsService settings, NotificationDispatcher notifications, JdbcTemplate jdbc,
            CustomerPortalService portal) {
        this.contracts = contracts;
        this.reminders = reminders;
        this.users = users;
        this.settings = settings;
        this.notifications = notifications;
        this.jdbc = jdbc;
        this.portal = portal;
    }

    public AmcListResponse list(String stage, UUID customerId) {
        if (!settings.isAmcEnabled()) {
            return new AmcListResponse(false, List.of());
        }
        List<AmcContract> rows = customerId == null
                ? contracts.findAll()
                : contracts.findByCustomerIdOrderByEndsOnAsc(customerId);
        LocalDate today = today();
        Map<UUID, String> names = names(rows);
        List<AmcContractResponse> mapped = rows.stream()
                .map(row -> toResponse(row, names, today))
                .filter(row -> stage == null || stage.isBlank() || row.stage().equals(stage))
                .sorted(Comparator.comparing(AmcContractResponse::endsOn))
                .toList();
        return new AmcListResponse(true, mapped);
    }

    public AmcListResponse myContracts(AuthenticatedUser customer) {
        if (!portal.current().isAmcVisible()) {
            return new AmcListResponse(false, List.of());
        }
        return list(null, customer.id());
    }

    public AmcContractResponse get(UUID id) {
        requireEnabled();
        return toResponse(require(id), names(List.of(require(id))), today());
    }

    public AmcContractResponse myContract(UUID id, AuthenticatedUser customer) {
        if (!settings.isAmcEnabled() || !portal.current().isAmcVisible()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Contract not found");
        }
        AmcContract contract = require(id);
        if (!contract.getCustomerId().equals(customer.id())) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Contract not found");
        }
        return toResponse(contract, names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse create(SaveAmcContractRequest request) {
        requireEnabled();
        User customer = requireCustomer(request.customerId());
        AmcContract contract = new AmcContract();
        contract.setCustomerId(customer.getId());
        contract.setReferenceNumber(nextReference());
        contract.setWorkflow(AmcWorkflow.NONE);
        applyDetails(contract, request.site(), request.equipment(), request.startsOn(), request.endsOn(),
                request.visitsIncluded(), request.visitsUsed() == null ? 0 : request.visitsUsed(),
                request.labourCovered(), request.partsCovered());
        contract.setUpdatedAt(Instant.now());
        return toResponse(contracts.save(contract), Map.of(customer.getId(), displayName(customer)), today());
    }

    @Transactional
    public AmcContractResponse update(UUID id, SaveAmcContractRequest request) {
        requireEnabled();
        AmcContract contract = require(id);
        if (contract.getSupersededById() != null) {
            throw new ApiException(ErrorCode.CONFLICT, "This contract was renewed. Open the current term.");
        }
        applyDetails(contract, request.site(), request.equipment(), request.startsOn(), request.endsOn(),
                request.visitsIncluded(),
                request.visitsUsed() == null ? contract.getVisitsUsed() : request.visitsUsed(),
                request.labourCovered(), request.partsCovered());
        contract.setUpdatedAt(Instant.now());
        return toResponse(contracts.save(contract), names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse requestRenewal(UUID id, AuthenticatedUser customer) {
        AmcContract contract = owned(id, customer);
        AmcStage stage = stage(contract, today());
        if (stage != AmcStage.EXPIRING) {
            throw new ApiException(ErrorCode.CONFLICT,
                    "Renewal opens in the last 30 days of the contract.");
        }
        contract.setWorkflow(AmcWorkflow.RENEWAL_REQUESTED);
        contract.setRenewalRequestedAt(Instant.now());
        contract.setUpdatedAt(Instant.now());
        contracts.save(contract);
        User person = users.findById(customer.id()).orElseThrow();
        notifications.publish(NotificationEvent.AMC_RENEWAL_REQUESTED, NotificationContext.create()
                .customer(customer.id())
                .reference(contract.getReferenceNumber())
                .detail(displayName(person))
                .contract(contract.getId()));
        return toResponse(contract, names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse markQuoted(UUID id, AmcNoteRequest request) {
        requireEnabled();
        AmcContract contract = requireOpen(id);
        if (contract.getWorkflow() != AmcWorkflow.RENEWAL_REQUESTED
                && contract.getWorkflow() != AmcWorkflow.QUOTED) {
            throw new ApiException(ErrorCode.CONFLICT, "Send a price after the customer applies for renewal.");
        }
        contract.setWorkflow(AmcWorkflow.QUOTED);
        if (request != null && request.note() != null && !request.note().isBlank()) {
            contract.setRenewalNote(request.note().trim());
        }
        contract.setUpdatedAt(Instant.now());
        contracts.save(contract);
        notifications.publish(NotificationEvent.AMC_RENEWAL_QUOTED, NotificationContext.create()
                .customer(contract.getCustomerId())
                .reference(contract.getReferenceNumber())
                .contract(contract.getId()));
        return toResponse(contract, names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse acceptRenewal(UUID id, AuthenticatedUser customer) {
        AmcContract contract = owned(id, customer);
        if (contract.getWorkflow() != AmcWorkflow.QUOTED) {
            throw new ApiException(ErrorCode.CONFLICT, "There is no renewal price to accept.");
        }
        contract.setWorkflow(AmcWorkflow.ACCEPTED);
        contract.setUpdatedAt(Instant.now());
        contracts.save(contract);
        User person = users.findById(customer.id()).orElseThrow();
        notifications.publish(NotificationEvent.AMC_RENEWAL_ACCEPTED, NotificationContext.create()
                .customer(customer.id())
                .reference(contract.getReferenceNumber())
                .detail(displayName(person))
                .contract(contract.getId()));
        return toResponse(contract, names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse requestChange(UUID id, AuthenticatedUser customer, AmcNoteRequest request) {
        AmcContract contract = owned(id, customer);
        if (contract.getWorkflow() != AmcWorkflow.QUOTED) {
            throw new ApiException(ErrorCode.CONFLICT, "There is no renewal price to change.");
        }
        if (request == null || request.note() == null || request.note().isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Write what should change.");
        }
        User person = users.findById(customer.id()).orElseThrow();
        contract.setWorkflow(AmcWorkflow.RENEWAL_REQUESTED);
        contract.setRenewalNote(request.note().trim());
        contract.setUpdatedAt(Instant.now());
        contracts.save(contract);
        notifications.publish(NotificationEvent.AMC_RENEWAL_CHANGE, NotificationContext.create()
                .customer(customer.id())
                .reference(contract.getReferenceNumber())
                .detail(displayName(person) + ": " + request.note().trim())
                .contract(contract.getId()));
        return toResponse(contract, names(List.of(contract)), today());
    }

    @Transactional
    public AmcContractResponse confirmRenewal(UUID id, ConfirmRenewalRequest request) {
        requireEnabled();
        AmcContract current = requireOpen(id);
        if (current.getWorkflow() == AmcWorkflow.NONE) {
            throw new ApiException(ErrorCode.CONFLICT, "Confirm a renewal after the customer applies.");
        }
        AmcContract next = new AmcContract();
        next.setCustomerId(current.getCustomerId());
        next.setReferenceNumber(nextReference());
        next.setWorkflow(AmcWorkflow.NONE);
        next.setPreviousContractId(current.getId());
        applyDetails(next, current.getSite(), current.getEquipment(), request.startsOn(), request.endsOn(),
                request.visitsIncluded() == null ? current.getVisitsIncluded() : request.visitsIncluded(),
                0,
                request.labourCovered() == null ? current.isLabourCovered() : request.labourCovered(),
                request.partsCovered() == null ? current.isPartsCovered() : request.partsCovered());
        next.setUpdatedAt(Instant.now());
        next = contracts.save(next);
        current.setSupersededById(next.getId());
        current.setUpdatedAt(Instant.now());
        contracts.save(current);
        notifications.publish(NotificationEvent.AMC_RENEWED, NotificationContext.create()
                .customer(next.getCustomerId())
                .reference(next.getReferenceNumber())
                .date(DISPLAY.format(next.getEndsOn()))
                .contract(next.getId()));
        return toResponse(next, names(List.of(next)), today());
    }

    /** Called with the company already on the thread, once per workshop. */
    @Transactional
    public int sendReminders(LocalDate today) {
        if (!settings.isAmcEnabled()) {
            return 0;
        }
        int sent = 0;
        for (AmcContract contract : contracts.findBySupersededByIdIsNullAndWorkflowOrderByEndsOnAsc(AmcWorkflow.NONE)) {
            long days = ChronoUnit.DAYS.between(today, contract.getEndsOn());
            if (!REMINDER_DAYS.contains((int) days)) {
                continue;
            }
            AmcReminder.Key key = new AmcReminder.Key(contract.getId(), (int) days);
            if (reminders.existsById(key)) {
                continue;
            }
            AmcReminder reminder = new AmcReminder();
            reminder.setId(key);
            reminder.setSentOn(today);
            reminders.save(reminder);
            notifications.publish(NotificationEvent.AMC_EXPIRING, NotificationContext.create()
                    .customer(contract.getCustomerId())
                    .reference(contract.getReferenceNumber())
                    .date(DISPLAY.format(contract.getEndsOn()))
                    .contract(contract.getId()));
            sent++;
        }
        return sent;
    }

    private AmcContract owned(UUID id, AuthenticatedUser customer) {
        if (!settings.isAmcEnabled() || !portal.current().isAmcVisible()) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Contract not found");
        }
        AmcContract contract = require(id);
        if (!contract.getCustomerId().equals(customer.id())) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Contract not found");
        }
        return contract;
    }

    private AmcContract requireOpen(UUID id) {
        AmcContract contract = require(id);
        if (contract.getSupersededById() != null) {
            throw new ApiException(ErrorCode.CONFLICT, "This contract was renewed. Open the current term.");
        }
        return contract;
    }

    private void requireEnabled() {
        if (!settings.isAmcEnabled()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    "Annual maintenance is turned off for this workshop.");
        }
    }

    private AmcContract require(UUID id) {
        AmcContract contract = contracts.findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Contract not found"));
        CompanyContext.requireSame(contract.getCompanyId(), "Contract not found");
        return contract;
    }

    private User requireCustomer(UUID customerId) {
        if (customerId == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Choose a customer.");
        }
        User user = users.findById(customerId)
                .orElseThrow(() -> new ApiException(ErrorCode.VALIDATION_ERROR, "Choose a customer."));
        if (user.getRole() != Role.CUSTOMER || user.getStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Choose an active customer.");
        }
        return user;
    }

    private void applyDetails(AmcContract contract, String site, String equipment, LocalDate startsOn,
            LocalDate endsOn, Integer visitsIncluded, int visitsUsed, Boolean labourCovered, Boolean partsCovered) {
        String cleanSite = required(site, "Enter the site.", 300);
        String cleanEquipment = required(equipment, "Enter the equipment covered.", 4000);
        if (startsOn == null || endsOn == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Enter the start and end dates.");
        }
        if (endsOn.isBefore(startsOn)) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "The end date is before the start date.");
        }
        if (visitsIncluded == null || visitsIncluded < 0 || visitsIncluded > 366) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Enter the visits included.");
        }
        if (visitsUsed < 0 || visitsUsed > visitsIncluded) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Visits used cannot pass the visits included.");
        }
        if (labourCovered == null || partsCovered == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Say whether labour and parts are covered.");
        }
        contract.setSite(cleanSite);
        contract.setEquipment(cleanEquipment);
        contract.setStartsOn(startsOn);
        contract.setEndsOn(endsOn);
        contract.setVisitsIncluded(visitsIncluded);
        contract.setVisitsUsed(visitsUsed);
        contract.setLabourCovered(labourCovered);
        contract.setPartsCovered(partsCovered);
    }

    private static String required(String value, String message, int max) {
        if (value == null || value.isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, message);
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, message);
        }
        return trimmed;
    }

    private String nextReference() {
        int year = today().getYear();
        Long seq = jdbc.queryForObject("SELECT nextval('amc_reference_seq')", Long.class);
        if (seq == null) {
            throw new ApiException(ErrorCode.INTERNAL_ERROR, "Could not number the contract");
        }
        return String.format("AMC-%d%06d", year, seq);
    }

    private Map<UUID, String> names(List<AmcContract> rows) {
        Map<UUID, String> names = new HashMap<>();
        for (AmcContract row : rows) {
            names.computeIfAbsent(row.getCustomerId(), id -> users.findById(id).map(this::displayName).orElse("Customer"));
        }
        return names;
    }

    private AmcContractResponse toResponse(AmcContract contract, Map<UUID, String> names, LocalDate today) {
        AmcStage stage = stage(contract, today);
        return new AmcContractResponse(
                contract.getId(),
                contract.getReferenceNumber(),
                contract.getCustomerId(),
                names.getOrDefault(contract.getCustomerId(), "Customer"),
                contract.getSite(),
                contract.getEquipment(),
                contract.getStartsOn(),
                contract.getEndsOn(),
                contract.getVisitsIncluded(),
                contract.getVisitsUsed(),
                contract.isLabourCovered(),
                contract.isPartsCovered(),
                stage.name(),
                stage.label(),
                contract.getRenewalNote(),
                contract.getRenewalRequestedAt(),
                contract.getPreviousContractId(),
                contract.getSupersededById());
    }

    private static AmcStage stage(AmcContract contract, LocalDate today) {
        return AmcStages.of(today, contract.getEndsOn(), contract.getWorkflow(), contract.getSupersededById() != null);
    }

    private String displayName(User user) {
        if (user.getName() != null && !user.getName().isBlank()) {
            return user.getName().trim();
        }
        return user.getUsername();
    }

    static LocalDate today() {
        return LocalDate.now(INDIA);
    }
}
