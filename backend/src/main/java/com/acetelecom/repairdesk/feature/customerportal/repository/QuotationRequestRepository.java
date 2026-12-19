package com.acetelecom.repairdesk.feature.customerportal.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationRequest;

public interface QuotationRequestRepository extends JpaRepository<QuotationRequest, UUID> {

    List<QuotationRequest> findAllByOrderByCreatedAtDesc();

    long countByDeviceTypeId(UUID deviceTypeId);
}
