package com.acetelecom.repairdesk.feature.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.feature.amc.dto.AmcContractResponse;
import com.acetelecom.repairdesk.feature.amc.dto.SaveAmcContractRequest;
import com.acetelecom.repairdesk.feature.amc.service.AmcService;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customer.dto.CreateCustomerAmc;
import com.acetelecom.repairdesk.feature.customer.dto.CreateCustomerRequest;
import com.acetelecom.repairdesk.feature.location.dto.ServiceLocationDto;
import com.acetelecom.repairdesk.feature.location.service.MapsService;
import com.acetelecom.repairdesk.feature.location.service.ServiceLocationApplier;
import com.acetelecom.repairdesk.feature.user.domain.AccountStatus;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock private UserRepository userRepo;
    @Mock private PasswordEncoder encoder;
    @Mock private MapsService maps;
    @Mock private AmcService amc;

    private CustomerService service;

    @BeforeEach
    void setUp() {
        service = new CustomerService(userRepo, encoder, new ServiceLocationApplier(maps), amc);
        CompanyContext.set(UUID.randomUUID());
        org.mockito.Mockito.lenient().when(encoder.encode(anyString())).thenReturn("hashed");
        org.mockito.Mockito.lenient().when(userRepo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId(UUID.randomUUID());
            }
            return u;
        });
    }

    @AfterEach
    void clearCompany() {
        CompanyContext.clear();
    }

    @Test
    void createWalkIn_generatesUsernameAndPassword() {
        when(userRepo.findActiveByMobile(anyString())).thenReturn(Optional.empty());
        when(userRepo.findActiveByUsername(anyString())).thenReturn(Optional.empty());

        var res = service.createWalkIn(new CreateCustomerRequest("Ravi Nair", "91234 56780", null, null, null, null));

        assertThat(res.username()).isEqualTo("9123456780");
        assertThat(res.role()).isEqualTo("CUSTOMER");
        assertThat(res.mustChangePassword()).isTrue();
        assertThat(res.generatedPassword()).isNotBlank();
        assertThat(res.generatedPassword()).hasSize(10);
    }

    @Test
    void createWalkIn_staffUsername_usesMobileInstead() {
        User staff = new User();
        staff.setId(UUID.randomUUID());
        staff.setUsername("Anita");
        staff.setRole(Role.STAFF);
        staff.setStatus(AccountStatus.ACTIVE);
        when(userRepo.findActiveByMobile(anyString())).thenReturn(Optional.empty());
        when(userRepo.findActiveByUsername("Anita")).thenReturn(Optional.of(staff));
        when(userRepo.findActiveByUsername("9123456780")).thenReturn(Optional.empty());

        var res = service.createWalkIn(
                new CreateCustomerRequest("Bhadra Residency", "91234 56780", "Anita", null, null, null));

        assertThat(res.username()).isEqualTo("9123456780");
        assertThat(res.name()).isEqualTo("Bhadra Residency");
    }

    @Test
    void createWalkIn_duplicateMobile_includesExistingId() {
        User existing = new User();
        existing.setId(UUID.randomUUID());
        existing.setRole(Role.CUSTOMER);
        existing.setStatus(AccountStatus.ACTIVE);
        when(userRepo.findActiveByMobile("9123456780")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() ->
                service.createWalkIn(new CreateCustomerRequest("Ravi", "91234 56780", null, null, null, null)))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException api = (ApiException) ex;
                    assertThat(api.getDetails()).containsEntry("existingCustomerId", existing.getId());
                });
    }

    @Test
    void createWalkIn_savesThePinAndTheContractTogether() {
        when(userRepo.findActiveByMobile(anyString())).thenReturn(Optional.empty());
        when(userRepo.findActiveByUsername(anyString())).thenReturn(Optional.empty());
        UUID contractId = UUID.randomUUID();
        when(amc.create(any(SaveAmcContractRequest.class))).thenReturn(new AmcContractResponse(
                contractId, "AMC-2026000032", UUID.randomUUID(), "Meera Shah",
                "Flat 12, Lokhandwala", "1.5 ton split AC",
                LocalDate.of(2026, 11, 11), LocalDate.of(2027, 11, 10),
                4, 0, true, false, "ACTIVE", "Active", null, null, null, null));

        var res = service.createWalkIn(new CreateCustomerRequest(
                "Meera Shah",
                "9820098200",
                "meera.shah",
                "Meera#2026",
                new ServiceLocationDto("Flat 12, Lokhandwala Complex", "Near Lokhandwala market",
                        "Mumbai", "400053", 19.1364, 72.8291, "MANUAL_PIN"),
                new CreateCustomerAmc("Flat 12, Lokhandwala", "1.5 ton split AC",
                        LocalDate.of(2026, 11, 11), LocalDate.of(2027, 11, 10),
                        4, 0, true, false)));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepo).save(saved.capture());
        assertThat(saved.getValue().getServiceLocation().getAddressLine())
                .isEqualTo("Flat 12, Lokhandwala Complex");
        assertThat(saved.getValue().getServiceLocation().getLatitude()).isEqualTo(19.1364);
        assertThat(saved.getValue().getServiceLocation().getLongitude()).isEqualTo(72.8291);
        assertThat(res.username()).isEqualTo("meera.shah");
        assertThat(res.mustChangePassword()).isFalse();
        assertThat(res.generatedPassword()).isNull();
        assertThat(res.amcContractId()).isEqualTo(contractId);
        assertThat(res.amcReferenceNumber()).isEqualTo("AMC-2026000032");
        verify(maps, never()).geocode(anyString());
    }
}
