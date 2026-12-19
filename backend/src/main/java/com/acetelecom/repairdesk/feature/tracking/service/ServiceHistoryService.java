package com.acetelecom.repairdesk.feature.tracking.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.service.CustomerPortalService;
import com.acetelecom.repairdesk.feature.job.domain.Job;
import com.acetelecom.repairdesk.feature.job.domain.JobStatus;
import com.acetelecom.repairdesk.feature.job.repository.JobRepository;
import com.acetelecom.repairdesk.feature.tracking.dto.ServiceHistoryDetail;
import com.acetelecom.repairdesk.feature.tracking.dto.ServiceHistoryItem;
import com.acetelecom.repairdesk.feature.tracking.dto.ServiceHistoryPage;
import com.acetelecom.repairdesk.feature.user.domain.User;

@Service
@Transactional(readOnly = true)
public class ServiceHistoryService {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 20;

    private final JobRepository jobs;
    private final CustomerPortalService portal;

    public ServiceHistoryService(JobRepository jobs, CustomerPortalService portal) {
        this.jobs = jobs;
        this.portal = portal;
    }

    public ServiceHistoryPage list(UUID customerId, int page, int size) {
        CustomerPortalSettings shop = requireHistory();
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        Page<Job> found = jobs.findByCustomerIdAndStatusOrderByCompletedAtDesc(
                customerId, JobStatus.COMPLETED, PageRequest.of(safePage, safeSize));
        return new ServiceHistoryPage(
                found.getContent().stream().map(job -> toItem(job, shop.isTechnicianDetails())).toList(),
                safePage,
                safeSize,
                found.getTotalElements(),
                found.hasNext());
    }

    public ServiceHistoryDetail detail(String referenceNumber, UUID customerId) {
        CustomerPortalSettings shop = requireHistory();
        Job job = jobs.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Service visit not found"));
        CompanyContext.requireSame(job.getCompanyId(), "Service visit not found");
        if (job.getCustomer() == null || !job.getCustomer().getId().equals(customerId)
                || job.getStatus() != JobStatus.COMPLETED) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Service visit not found");
        }
        return new ServiceHistoryDetail(
                job.getReferenceNumber(),
                job.getDeviceCategory().getName(),
                job.getDeviceBrand(),
                job.getDeviceModel(),
                job.getIssueDescription(),
                job.getResolutionSummary(),
                technicianName(job, shop.isTechnicianDetails()),
                job.getCompletedAt(),
                job.getRequest() == null ? null : job.getRequest().getId());
    }

    private CustomerPortalSettings requireHistory() {
        CustomerPortalSettings shop = portal.current();
        if (!shop.isServiceHistory()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Service history is turned off for this shop");
        }
        return shop;
    }

    private static ServiceHistoryItem toItem(Job job, boolean showTechnician) {
        return new ServiceHistoryItem(
                job.getReferenceNumber(),
                job.getDeviceCategory().getName(),
                shortIssue(job.getIssueDescription()),
                technicianName(job, showTechnician),
                "Completed",
                job.getCompletedAt());
    }

    private static String technicianName(Job job, boolean showTechnician) {
        if (!showTechnician) {
            return null;
        }
        User person = job.getAssignedTechnician();
        if (person == null || person.getName() == null || person.getName().isBlank()) {
            return null;
        }
        return person.getName();
    }

    private static String shortIssue(String issue) {
        if (issue == null) {
            return "";
        }
        String trimmed = issue.trim().replaceAll("\\s+", " ");
        if (trimmed.length() <= 80) {
            return trimmed;
        }
        return trimmed.substring(0, 77) + "...";
    }
}
