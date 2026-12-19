package com.acetelecom.repairdesk.feature.tracking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService;
import com.acetelecom.repairdesk.feature.devicecategory.domain.DeviceCategory;
import com.acetelecom.repairdesk.feature.job.domain.Job;
import com.acetelecom.repairdesk.feature.job.domain.JobStatus;
import com.acetelecom.repairdesk.feature.job.repository.JobRepository;
import com.acetelecom.repairdesk.feature.request.domain.RepairRequest;
import com.acetelecom.repairdesk.feature.user.domain.User;

@ExtendWith(MockitoExtension.class)
class ServiceHistoryServiceTest {

    @Mock private JobRepository jobs;
    @Mock private CustomerPortalService portal;

    private ServiceHistoryService history;
    private UUID companyId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        customerId = UUID.randomUUID();
        CompanyContext.set(companyId);
        history = new ServiceHistoryService(jobs, portal);
    }

    @AfterEach
    void tearDown() {
        CompanyContext.clear();
    }

    @Test
    void historyIsRejectedWhenTheShopTurnsItOff() {
        CustomerPortalSettings shop = new CustomerPortalSettings();
        shop.setServiceHistory(false);
        when(portal.current()).thenReturn(shop);

        assertThatThrownBy(() -> history.list(customerId, 0, 20))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    @Test
    void listShowsCompletedVisitsAndHidesTheTechnicianWhenThatSwitchIsOff() {
        CustomerPortalSettings shop = new CustomerPortalSettings();
        shop.setTechnicianDetails(false);
        when(portal.current()).thenReturn(shop);
        Job job = completedJob("RD-2026001001", "Lobby cameras have no picture");
        when(jobs.findByCustomerIdAndStatusOrderByCompletedAtDesc(
                eq(customerId), eq(JobStatus.COMPLETED), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(job)));

        var page = history.list(customerId, 0, 50);

        assertThat(page.size()).isEqualTo(20);
        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).deviceType()).isEqualTo("CCTV Camera");
        assertThat(page.items().get(0).status()).isEqualTo("Completed");
        assertThat(page.items().get(0).technicianName()).isNull();
        assertThat(page.items().get(0).summary()).isEqualTo("Lobby cameras have no picture");
    }

    @Test
    void anotherCustomersVisitIsNotFound() {
        when(portal.current()).thenReturn(new CustomerPortalSettings());
        Job job = completedJob("RD-2026001001", "Gate camera offline");
        User someoneElse = new User();
        someoneElse.setId(UUID.randomUUID());
        job.setCustomer(someoneElse);
        when(jobs.findByReferenceNumber("RD-2026001001")).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> history.detail("RD-2026001001", customerId))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void anOpenJobIsNotServiceHistory() {
        when(portal.current()).thenReturn(new CustomerPortalSettings());
        Job job = completedJob("RD-2026001001", "Recorder not saving");
        job.setStatus(JobStatus.IN_PROGRESS);
        when(jobs.findByReferenceNumber("RD-2026001001")).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> history.detail("RD-2026001001", customerId))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void detailShowsTheResolutionAndTheCustomersOwnRequest() {
        when(portal.current()).thenReturn(new CustomerPortalSettings());
        Job job = completedJob("RD-2026001001", "Lobby cameras have no picture");
        job.setResolutionSummary("Replaced the lobby camera power supply.");
        when(jobs.findByReferenceNumber("RD-2026001001")).thenReturn(Optional.of(job));

        var detail = history.detail("RD-2026001001", customerId);

        assertThat(detail.resolutionSummary()).isEqualTo("Replaced the lobby camera power supply.");
        assertThat(detail.technicianName()).isEqualTo("Rahul");
        assertThat(detail.requestId()).isEqualTo(job.getRequest().getId());
        assertThat(detail.deviceBrand()).isEqualTo("Hikvision");
    }

    private Job completedJob(String reference, String issue) {
        User customer = new User();
        customer.setId(customerId);
        User technician = new User();
        technician.setId(UUID.randomUUID());
        technician.setName("Rahul");
        DeviceCategory category = new DeviceCategory();
        category.setName("CCTV Camera");
        RepairRequest request = new RepairRequest();
        request.setId(UUID.randomUUID());
        Job job = new Job();
        job.setId(UUID.randomUUID());
        job.setCompanyId(companyId);
        job.setCustomer(customer);
        job.setAssignedTechnician(technician);
        job.setDeviceCategory(category);
        job.setDeviceBrand("Hikvision");
        job.setDeviceModel("DS-2CD");
        job.setReferenceNumber(reference);
        job.setIssueDescription(issue);
        job.setStatus(JobStatus.COMPLETED);
        job.setCompletedAt(Instant.parse("2026-11-12T08:30:00Z"));
        job.setRequest(request);
        return job;
    }
}
