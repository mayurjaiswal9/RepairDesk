package com.acetelecom.repairdesk.feature.amc.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.amc.domain.AmcContract;
import com.acetelecom.repairdesk.feature.amc.domain.AmcWorkflow;

public interface AmcContractRepository extends JpaRepository<AmcContract, UUID> {

    List<AmcContract> findByCustomerIdOrderByEndsOnAsc(UUID customerId);

    List<AmcContract> findBySupersededByIdIsNullAndWorkflowOrderByEndsOnAsc(AmcWorkflow workflow);
}
