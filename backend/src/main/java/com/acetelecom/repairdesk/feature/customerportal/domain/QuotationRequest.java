package com.acetelecom.repairdesk.feature.customerportal.domain;

import java.util.UUID;

import org.hibernate.annotations.Filter;

import com.acetelecom.repairdesk.common.domain.TenantEntity;
import com.acetelecom.repairdesk.feature.company.CompanyFilters;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "quotation_requests")
@Filter(name = CompanyFilters.NAME, condition = CompanyFilters.CONDITION)
@Getter
@Setter
@NoArgsConstructor
public class QuotationRequest extends TenantEntity {

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "device_type_id", nullable = false)
    private UUID deviceTypeId;

    @Column(name = "device_type_name", nullable = false, length = 80)
    private String deviceTypeName;

    @Column(columnDefinition = "text")
    private String details;

    @Column(name = "reference_number", nullable = false, length = 30)
    private String referenceNumber;

    @Column(nullable = false, length = 20)
    private String status = "SUBMITTED";
}
