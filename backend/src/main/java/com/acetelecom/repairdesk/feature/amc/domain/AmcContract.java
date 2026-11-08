package com.acetelecom.repairdesk.feature.amc.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.annotations.Filter;

import com.acetelecom.repairdesk.common.domain.TenantEntity;
import com.acetelecom.repairdesk.feature.company.CompanyFilters;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "amc_contracts")
@Filter(name = CompanyFilters.NAME, condition = CompanyFilters.CONDITION)
@Getter
@Setter
@NoArgsConstructor
public class AmcContract extends TenantEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "reference_number", nullable = false, length = 20)
    private String referenceNumber;

    @Column(nullable = false, length = 300)
    private String site;

    @Column(nullable = false, columnDefinition = "text")
    private String equipment;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(name = "visits_included", nullable = false)
    private int visitsIncluded;

    @Column(name = "visits_used", nullable = false)
    private int visitsUsed;

    @Column(name = "labour_covered", nullable = false)
    private boolean labourCovered;

    @Column(name = "parts_covered", nullable = false)
    private boolean partsCovered;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AmcWorkflow workflow = AmcWorkflow.NONE;

    @Column(name = "renewal_note", columnDefinition = "text")
    private String renewalNote;

    @Column(name = "renewal_requested_at")
    private Instant renewalRequestedAt;

    @Column(name = "previous_contract_id")
    private UUID previousContractId;

    @Column(name = "superseded_by_id")
    private UUID supersededById;
}
