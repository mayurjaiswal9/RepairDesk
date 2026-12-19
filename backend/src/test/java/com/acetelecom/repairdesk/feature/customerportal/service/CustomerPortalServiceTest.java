package com.acetelecom.repairdesk.feature.customerportal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customerportal.domain.CustomerPortalSettings;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationDeviceType;
import com.acetelecom.repairdesk.feature.customerportal.domain.QuotationRequest;
import com.acetelecom.repairdesk.feature.customerportal.repository.CustomerPortalSettingsRepository;
import com.acetelecom.repairdesk.feature.customerportal.repository.QuotationDeviceTypeRepository;
import com.acetelecom.repairdesk.feature.customerportal.repository.QuotationRequestRepository;
import com.acetelecom.repairdesk.feature.notification.domain.NotificationEvent;
import com.acetelecom.repairdesk.feature.notification.service.NotificationDispatcher;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;

@ExtendWith(MockitoExtension.class)
class CustomerPortalServiceTest {

    @Mock private CustomerPortalSettingsRepository settings;
    @Mock private QuotationDeviceTypeRepository deviceTypes;
    @Mock private QuotationRequestRepository requests;
    @Mock private UserRepository users;
    @Mock private NotificationDispatcher notifications;
    @Mock private JdbcTemplate jdbc;
    @Mock private PlatformTransactionManager transactions;

    private CustomerPortalService service;
    private UUID companyId;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        CompanyContext.set(companyId);
        service = new CustomerPortalService(settings, deviceTypes, requests, users, notifications, jdbc, transactions);
    }

    @AfterEach
    void tearDown() {
        CompanyContext.clear();
    }

    @Test
    void newShopStartsWithTheSpecificationDefaults() {
        CustomerPortalSettings row = new CustomerPortalSettings();
        assertThat(row.isServiceRequests()).isTrue();
        assertThat(row.isQuotations()).isTrue();
        assertThat(row.isPayments()).isFalse();
        assertThat(row.isLiveTracking()).isFalse();
        assertThat(row.isJobStatus()).isTrue();
        assertThat(row.isServiceHistory()).isTrue();
        assertThat(row.isNotifyJobCompletion()).isTrue();
        assertThat(row.allowsCustomerNotice(NotificationEvent.JOB_COMPLETED)).isTrue();
        row.setNotifyJobCompletion(false);
        assertThat(row.allowsCustomerNotice(NotificationEvent.JOB_COMPLETED)).isFalse();
        assertThat(row.allowsCustomerNotice(NotificationEvent.JOB_ASSIGNED)).isTrue();
    }

    @Test
    void duplicateDeviceTypeIsRejected() {
        when(deviceTypes.findByCompanyIdAndNameIgnoreCase(companyId, "CCTV Camera"))
                .thenReturn(Optional.of(new QuotationDeviceType()));

        assertThatThrownBy(() -> service.addDeviceType("  CCTV Camera  "))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT);
        verify(deviceTypes, never()).save(any());
    }

    @Test
    void deviceTypeUsedByARequestCannotBeRemoved() {
        UUID typeId = UUID.randomUUID();
        QuotationDeviceType type = new QuotationDeviceType();
        type.setId(typeId);
        type.setCompanyId(companyId);
        type.setName("DVR / NVR");
        when(deviceTypes.findById(typeId)).thenReturn(Optional.of(type));
        when(requests.countByDeviceTypeId(typeId)).thenReturn(1L);

        assertThatThrownBy(() -> service.removeDeviceType(typeId))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT);
        verify(deviceTypes, never()).delete(any());
    }

    @Test
    void customerCannotSubmitWhenQuotationsAreOff() {
        CustomerPortalSettings row = new CustomerPortalSettings();
        row.setQuotations(false);
        when(settings.findByCompanyId(companyId)).thenReturn(Optional.of(row));

        assertThatThrownBy(() -> service.submit(UUID.randomUUID(), "Need four cameras",
                new AuthenticatedUser(UUID.randomUUID(), "meera", "CUSTOMER")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
        verify(requests, never()).save(any());
    }

    @Test
    void customerSubmissionStoresTheShopDeviceTypeAndAReference() {
        UUID customerId = UUID.randomUUID();
        UUID typeId = UUID.randomUUID();
        CustomerPortalSettings row = new CustomerPortalSettings();
        QuotationDeviceType type = new QuotationDeviceType();
        type.setId(typeId);
        type.setCompanyId(companyId);
        type.setName("EPABX System");
        User customer = new User();
        customer.setId(customerId);
        customer.setName("Meera Rao");
        when(settings.findByCompanyId(companyId)).thenReturn(Optional.of(row));
        when(deviceTypes.findById(typeId)).thenReturn(Optional.of(type));
        when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(4L);
        when(requests.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        QuotationRequest saved = service.submit(typeId, "  Two lines for the office  ",
                new AuthenticatedUser(customerId, "meera", "CUSTOMER"));

        assertThat(saved.getCustomerId()).isEqualTo(customerId);
        assertThat(saved.getDeviceTypeName()).isEqualTo("EPABX System");
        assertThat(saved.getDetails()).isEqualTo("Two lines for the office");
        assertThat(saved.getReferenceNumber()).startsWith("QR-");
        assertThat(saved.getReferenceNumber()).endsWith("000004");
        assertThat(saved.getStatus()).isEqualTo("SUBMITTED");
        verify(notifications).publish(eq(NotificationEvent.QUOTATION_SUBMITTED), any());
    }

    @Test
    void anotherShopsDeviceTypeIsRejected() {
        UUID typeId = UUID.randomUUID();
        QuotationDeviceType type = new QuotationDeviceType();
        type.setId(typeId);
        type.setCompanyId(UUID.randomUUID());
        type.setName("Solar Installation");
        CustomerPortalSettings row = new CustomerPortalSettings();
        when(settings.findByCompanyId(companyId)).thenReturn(Optional.of(row));
        when(deviceTypes.findById(typeId)).thenReturn(Optional.of(type));

        assertThatThrownBy(() -> service.submit(typeId, null,
                new AuthenticatedUser(UUID.randomUUID(), "meera", "CUSTOMER")))
                .isInstanceOf(ApiException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_FOUND);
    }
}
