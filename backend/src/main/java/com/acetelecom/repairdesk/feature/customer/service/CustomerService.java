package com.acetelecom.repairdesk.feature.customer.service;

import java.security.SecureRandom;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.amc.dto.AmcContractResponse;
import com.acetelecom.repairdesk.feature.amc.dto.SaveAmcContractRequest;
import com.acetelecom.repairdesk.feature.amc.service.AmcService;
import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.customer.dto.CreateCustomerAmc;
import com.acetelecom.repairdesk.feature.customer.dto.CreateCustomerRequest;
import com.acetelecom.repairdesk.feature.customer.dto.CreateCustomerResponse;
import com.acetelecom.repairdesk.feature.location.domain.ServiceLocation;
import com.acetelecom.repairdesk.feature.location.service.ServiceLocationApplier;
import com.acetelecom.repairdesk.feature.user.domain.AccountStatus;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.feature.user.domain.User;
import com.acetelecom.repairdesk.feature.user.repository.UserRepository;

@Service
@Transactional
public class CustomerService {

    private static final String PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789#@$%";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final ServiceLocationApplier locations;
    private final AmcService amc;

    public CustomerService(UserRepository userRepo, PasswordEncoder passwordEncoder,
            ServiceLocationApplier locations, AmcService amc) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.locations = locations;
        this.amc = amc;
    }

    public CreateCustomerResponse createWalkIn(CreateCustomerRequest req) {
        String mobile = req.mobile().replaceAll("[\\s\\-]", "");
        String providedPassword = req.password() == null ? "" : req.password().strip();
        if (!providedPassword.isEmpty() && providedPassword.length() < 8) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR,
                    "Password must be at least 8 characters");
        }

        userRepo.findActiveByMobile(mobile).ifPresent(existing -> {
            throw conflict("Mobile already registered", existing);
        });

        String username = deriveUsername(req.username(), mobile);

        boolean generated = providedPassword.isEmpty();
        String rawPassword = generated ? generatePassword() : providedPassword;

        User user = new User();
        UUID companyId = CompanyContext.get();
        if (companyId == null) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Sign in again");
        }
        user.setCompanyId(companyId);
        user.setName(req.name().strip());
        user.setMobile(mobile);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(Role.CUSTOMER);
        user.setStatus(AccountStatus.ACTIVE);
        user.setMustChangePassword(generated);
        if (req.serviceLocation() != null && req.serviceLocation().hasContent()) {
            ServiceLocation location = new ServiceLocation();
            locations.apply(location, req.serviceLocation());
            user.setServiceLocation(location);
        }
        user = userRepo.save(user);

        CreateCustomerAmc contract = req.amc();
        if (contract == null) {
            return CreateCustomerResponse.from(user, generated ? rawPassword : null);
        }
        AmcContractResponse saved = amc.create(new SaveAmcContractRequest(
                user.getId(),
                contract.site(),
                contract.equipment(),
                contract.startsOn(),
                contract.endsOn(),
                contract.visitsIncluded(),
                contract.visitsUsed(),
                contract.labourCovered(),
                contract.partsCovered()));
        return CreateCustomerResponse.from(user, generated ? rawPassword : null,
                saved.id(), saved.referenceNumber());
    }

    private String deriveUsername(String requested, String mobile) {
        String digits = mobile.replaceAll("\\D", "");
        String fromMobile = digits.isEmpty()
                ? "c" + UUID.randomUUID().toString().substring(0, 8)
                : digits;
        String asked = requested == null ? "" : requested.strip();
        if (!asked.isEmpty()) {
            var taken = userRepo.findActiveByUsername(asked);
            if (taken.isPresent() && taken.get().getRole() != Role.CUSTOMER) {
                asked = "";
            }
        }
        return unique(asked.isEmpty() ? fromMobile : asked);
    }

    /** A staff login such as Anita must not become the customer login Anita2, Anita3. */
    private String unique(String base) {
        String candidate = base;
        int n = 2;
        while (userRepo.findActiveByUsername(candidate).isPresent()) {
            candidate = base + n;
            n++;
        }
        return candidate;
    }

    private static String generatePassword() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    private static ApiException conflict(String message, User existing) {
        if (existing.getRole() == Role.CUSTOMER) {
            return new ApiException(ErrorCode.CONFLICT, message,
                    Map.of("existingCustomerId", existing.getId()));
        }
        return new ApiException(ErrorCode.CONFLICT, message);
    }
}
