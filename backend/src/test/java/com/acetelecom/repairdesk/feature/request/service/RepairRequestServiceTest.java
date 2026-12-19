package com.acetelecom.repairdesk.feature.request.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.feature.audit.service.AuditService;
import com.acetelecom.repairdesk.feature.devicecategory.domain.DeviceCategory;
import com.acetelecom.repairdesk.feature.devicecategory.repository.DeviceCategoryRepository;
import com.acetelecom.repairdesk.feature.job.domain.Job;
import com.acetelecom.repairdesk.feature.job.dto.JobResponse;
import com.acetelecom.repairdesk.feature.job.repository.JobRepository;
import com.acetelecom.repairdesk.feature.job.service.JobService;
import com.acetelecom.repairdesk.feature.location.service.ServiceLocationApplier;
import com.acetelecom.repairdesk.feature.notification.service.NotificationDispatcher;
import com.acetelecom.repairdesk.feature.request.domain.Priority;
import com.acetelecom.repairdesk.feature.request.domain.RepairRequest;
import com.acetelecom.repairdesk.feature.request.domain.RequestStatus;
import com.acetelecom.repairdesk.feature.request.dto.CreateRequestDto;
import com.acetelecom.repairdesk.feature.request.repository.RepairRequestRepository;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;

/** TEST-002: Repair request lifecycle. */
@ExtendWith(MockitoExtension.class)
class RepairRequestServiceTest {

    @Mock private RepairRequestRepository requestRepo;
    @Mock private DeviceCategoryRepository categoryRepo;
    @Mock private UserRepository userRepo;
    @Mock private JobRepository jobRepo;
    @Mock private JdbcTemplate jdbc;
    @Mock private AuditService auditService;
    @Mock private JobService jobService;
    @Mock private NotificationDispatcher notifications;
    @Mock private ServiceLocationApplier locationApplier;
    @Mock private com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService portal;

    private RepairRequestService service;
    private AuthenticatedUser customerActor;
    private AuthenticatedUser staffActor;

    @BeforeEach
    void setUp() {
        service = new RepairRequestService(requestRepo, categoryRepo,
                userRepo, jobRepo, jdbc, auditService, jobService, notifications, locationApplier, portal);

        UUID customerId = UUID.randomUUID();
        customerActor = new AuthenticatedUser(customerId, "cust1", "CUSTOMER");
        staffActor = new AuthenticatedUser(UUID.randomUUID(), "staff1", "STAFF");
    }

    // ── cancel ────────────────────────────────────────────────────────────────

    @Test
    void cancel_ownPendingRequest_succeeds() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, customerActor.id(),
                RequestStatus.PENDING_REVIEW);
        when(requestRepo.findById(reqId)).thenReturn(Optional.of(req));

        service.cancel(reqId, customerActor);

        assertThat(req.getStatus()).isEqualTo(RequestStatus.CANCELLED);
    }

    @Test
    void cancel_notOwner_throwsForbidden() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, UUID.randomUUID(),
                RequestStatus.PENDING_REVIEW);
        when(requestRepo.findById(reqId)).thenReturn(Optional.of(req));

        assertThatThrownBy(() -> service.cancel(reqId, customerActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void cancel_approvedRequest_throwsConflict() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, customerActor.id(),
                RequestStatus.APPROVED);
        when(requestRepo.findById(reqId)).thenReturn(Optional.of(req));

        assertThatThrownBy(() -> service.cancel(reqId, customerActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cancelled");
    }

    // ── setPriority (RV-005) ─────────────────────────────────────────────────

    @Test
    void setPriority_byStaff_updatesPriority() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, UUID.randomUUID(),
                RequestStatus.PENDING_REVIEW);
        req.setPriority(Priority.NORMAL);
        when(requestRepo.findById(reqId)).thenReturn(Optional.of(req));
        when(requestRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.setPriority(reqId, "HIGH", staffActor);

        assertThat(req.getPriority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void setPriority_unknownValue_throwsValidationError() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, UUID.randomUUID(),
                RequestStatus.PENDING_REVIEW);
        when(requestRepo.findById(reqId)).thenReturn(Optional.of(req));

        assertThatThrownBy(() -> service.setPriority(reqId, "SUPER_URGENT", staffActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Unknown priority");
    }

    @Test
    void setPriority_byCustomer_throwsForbidden() {
        UUID reqId = UUID.randomUUID();
        RepairRequest req = buildRequest(reqId, customerActor.id(),
                RequestStatus.PENDING_REVIEW);

        assertThatThrownBy(() -> service.setPriority(reqId, "HIGH", customerActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Staff or Admin");
    }

    @Test
    void create_staffAssisted_createsJobForTheCustomer() {
        UUID ownerId = UUID.randomUUID();
        User owner = new User();
        owner.setId(ownerId);
        owner.setUsername("9123456780");
        owner.setName("Bhadra Residency");
        owner.setRole(Role.CUSTOMER);
        owner.setStatus(com.acetelecom.repairdesk.feature.user.domain.AccountStatus.ACTIVE);
        User staff = new User();
        staff.setId(staffActor.id());
        staff.setUsername("Anita3");
        staff.setRole(Role.STAFF);
        DeviceCategory cat = new DeviceCategory();
        cat.setId(UUID.randomUUID());
        cat.setName("Boom Barrier");
        AtomicReference<RepairRequest> saved = new AtomicReference<>();
        when(userRepo.findById(staffActor.id())).thenReturn(Optional.of(staff));
        when(userRepo.findById(ownerId)).thenReturn(Optional.of(owner));
        when(categoryRepo.findById(cat.getId())).thenReturn(Optional.of(cat));
        when(jdbc.queryForObject(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(Long.class))).thenReturn(42L);
        when(requestRepo.save(any())).thenAnswer(inv -> {
            RepairRequest r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            saved.set(r);
            return r;
        });
        when(requestRepo.findById(any())).thenAnswer(inv -> Optional.ofNullable(saved.get()));
        UUID jobId = UUID.randomUUID();
        JobResponse created = org.mockito.Mockito.mock(JobResponse.class);
        when(created.id()).thenReturn(jobId);
        when(jobService.approve(any(), any(), any(), any())).thenAnswer(inv -> {
            saved.get().setStatus(RequestStatus.APPROVED);
            return created;
        });
        Job job = new Job();
        job.setId(jobId);
        when(jobRepo.findById(jobId)).thenReturn(Optional.of(job));

        CreateRequestDto dto = new CreateRequestDto(
                cat.getId(), "Bhadra Residency", "9876543210", null,
                "Magnetic", "6 metre arm", null, null, null,
                "Arm stays down and vehicles cannot pass.",
                LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                ownerId, false, null, null, "WALK_IN", null);

        var res = service.create(dto, staffActor);

        assertThat(res.customerId()).isEqualTo(ownerId);
        assertThat(res.customerUsername()).isEqualTo("9123456780");
        assertThat(res.origin().name()).isEqualTo("STAFF_ASSISTED");
        assertThat(res.status()).isEqualTo(RequestStatus.APPROVED);
        assertThat(res.jobId()).isEqualTo(jobId);
        verify(jobService).approve(saved.get().getId(), staffActor, null, null);
    }

    @Test
    void create_staffWithoutCustomer_isRejected() {
        User staff = new User();
        staff.setId(staffActor.id());
        staff.setUsername("Anita3");
        staff.setRole(Role.STAFF);
        when(userRepo.findById(staffActor.id())).thenReturn(Optional.of(staff));
        DeviceCategory cat = new DeviceCategory();
        cat.setId(UUID.randomUUID());
        CreateRequestDto dto = new CreateRequestDto(
                cat.getId(), "Bhadra Residency", "9876543210", null,
                null, null, null, null, null,
                "Arm stays down and vehicles cannot pass.",
                LocalDate.now().plusDays(1), LocalTime.of(10, 0),
                null, true, null, null, "PHONE", null);

        assertThatThrownBy(() -> service.create(dto, staffActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Select the customer");
        verify(jobService, never()).approve(any(), any(), any(), any());
    }

    @Test
    void create_customerApp_staysPending() {
        User cust = new User();
        cust.setId(customerActor.id());
        cust.setUsername("cust1");
        cust.setRole(Role.CUSTOMER);
        DeviceCategory cat = new DeviceCategory();
        cat.setId(UUID.randomUUID());
        cat.setName("CCTV");
        when(userRepo.findById(customerActor.id())).thenReturn(Optional.of(cust));
        when(categoryRepo.findById(cat.getId())).thenReturn(Optional.of(cat));
        when(jdbc.queryForObject(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(Long.class))).thenReturn(7L);
        when(requestRepo.save(any())).thenAnswer(inv -> {
            RepairRequest r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        CreateRequestDto dto = new CreateRequestDto(
                cat.getId(), "Meera Rao", "9800001001", null,
                null, null, null, null, null,
                "Camera in the lobby has no picture.",
                LocalDate.now().plusDays(1), LocalTime.of(11, 0),
                null, true, "HIGH", null, null, null);

        var res = service.create(dto, customerActor);

        assertThat(res.customerId()).isEqualTo(customerActor.id());
        assertThat(res.status()).isEqualTo(RequestStatus.PENDING_REVIEW);
        assertThat(res.jobId()).isNull();
        verify(jobService, never()).approve(any(), any(), any(), any());
        verify(portal).requireServiceRequests();
    }

    @Test
    void create_customerApp_rejectedWhenTheShopTurnsRequestsOff() {
        doThrow(new ApiException(com.acetelecom.repairdesk.common.error.ErrorCode.FORBIDDEN,
                "This shop is not taking customer service requests"))
                .when(portal).requireServiceRequests();
        CreateRequestDto dto = new CreateRequestDto(
                UUID.randomUUID(), "Meera Rao", "9800001001", null,
                null, null, null, null, null,
                "Camera in the lobby has no picture.",
                LocalDate.now().plusDays(1), LocalTime.of(11, 0),
                null, true, "HIGH", null, null, null);

        assertThatThrownBy(() -> service.create(dto, customerActor))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not taking");
        verify(requestRepo, never()).save(any());
    }

    // ── Builders ──────────────────────────────────────────────────────────────

    private RepairRequest buildRequest(UUID id, UUID customerId, RequestStatus status) {
        RepairRequest req = new RepairRequest();
        req.setId(id);
        req.setStatus(status);
        req.setReferenceNumber("RD-2026000001");
        req.setPriority(Priority.NORMAL);
        User customer = new User();
        customer.setId(customerId);
        req.setCustomer(customer);
        req.setDeviceCategory(new DeviceCategory());
        req.setContactName("Test User");
        req.setContactMobile("9999999999");
        req.setIssueDescription("Cracked screen");
        req.setPreferredDate(LocalDate.now().plusDays(2));
        req.setPreferredTime(LocalTime.of(10, 0));
        return req;
    }
}
