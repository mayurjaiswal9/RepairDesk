package com.acetelecom.repairdesk.feature.customerportal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationDeviceType;

public interface QuotationDeviceTypeRepository extends JpaRepository<QuotationDeviceType, UUID> {

    List<QuotationDeviceType> findAllByOrderByNameAsc();

    Optional<QuotationDeviceType> findByCompanyIdAndNameIgnoreCase(UUID companyId, String name);
}
