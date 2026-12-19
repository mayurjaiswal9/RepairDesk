package com.acetelecom.repairdesk.feature.customerportal.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;

public interface CustomerPortalSettingsRepository extends JpaRepository<CustomerPortalSettings, UUID> {

    Optional<CustomerPortalSettings> findByCompanyId(UUID companyId);
}
