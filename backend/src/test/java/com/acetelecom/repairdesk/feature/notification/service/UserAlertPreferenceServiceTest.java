package com.acetelecom.repairdesk.feature.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.feature.notification.domain.AlertCategory;
import com.acetelecom.repairdesk.feature.notification.domain.UserAlertPreference;
import com.acetelecom.repairdesk.feature.notification.dto.AlertPreferenceRequest;
import com.acetelecom.repairdesk.feature.notification.repository.UserAlertPreferenceRepository;
import com.acetelecom.repairdesk.security.AuthenticatedUser;
import com.acetelecom.repairdesk.security.CurrentUser;

@ExtendWith(MockitoExtension.class)
class UserAlertPreferenceServiceTest {

    @Mock private UserAlertPreferenceRepository repository;
    @Mock private CurrentUser currentUser;

    private UserAlertPreferenceService service;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        service = new UserAlertPreferenceService(repository, currentUser);
    }

    @Test
    void aNewOfficeUserHasEveryAlertOff() {
        when(currentUser.get()).thenReturn(new AuthenticatedUser(userId, "admin", "ADMIN", UUID.randomUUID()));
        when(repository.findByUserId(userId)).thenReturn(List.of());

        var response = service.current();

        assertThat(response.smsAvailable()).isFalse();
        assertThat(response.categories()).hasSize(AlertCategory.values().length);
        assertThat(response.categories()).allMatch(item -> !item.mobilePush() && !item.sms());
    }

    @Test
    void unknownCategoryIsRejected() {
        when(currentUser.get()).thenReturn(new AuthenticatedUser(userId, "staff", "STAFF", UUID.randomUUID()));

        assertThatThrownBy(() -> service.replace(List.of(
                new AlertPreferenceRequest("NOT_A_CATEGORY", true, false))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Unknown alert category");
    }

    @Test
    void customersCannotChangeTheseSwitches() {
        when(currentUser.get()).thenReturn(new AuthenticatedUser(userId, "meera", "CUSTOMER", UUID.randomUUID()));

        assertThatThrownBy(() -> service.current())
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("admin and staff");
    }

    @Test
    void pushStaysOffWhenNoRowExists() {
        when(repository.findByUserIdAndCategory(userId, AlertCategory.QUOTATION.name()))
                .thenReturn(Optional.empty());

        assertThat(service.pushEnabled(userId, AlertCategory.QUOTATION)).isFalse();
    }

    @Test
    void pushFollowsTheSavedRow() {
        UserAlertPreference row = new UserAlertPreference();
        row.setChannelPush(true);
        when(repository.findByUserIdAndCategory(userId, AlertCategory.QUOTATION.name()))
                .thenReturn(Optional.of(row));

        assertThat(service.pushEnabled(userId, AlertCategory.QUOTATION)).isTrue();
    }

    @Test
    void replaceStoresTheSwitchesThatWereSent() {
        when(currentUser.get()).thenReturn(new AuthenticatedUser(userId, "admin", "ADMIN", UUID.randomUUID()));
        when(repository.findByUserIdAndCategory(any(), any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.findByUserId(userId)).thenAnswer(invocation -> {
            UserAlertPreference row = new UserAlertPreference();
            row.setCategory(AlertCategory.QUOTATION.name());
            row.setChannelPush(true);
            return List.of(row);
        });

        var response = service.replace(List.of(
                new AlertPreferenceRequest(AlertCategory.QUOTATION.name(), true, true)));

        var quotation = response.categories().stream()
                .filter(item -> item.key().equals(AlertCategory.QUOTATION.name()))
                .findFirst()
                .orElseThrow();
        assertThat(quotation.mobilePush()).isTrue();
        assertThat(response.categories().stream().filter(item -> !item.key().equals(AlertCategory.QUOTATION.name())))
                .allMatch(item -> !item.mobilePush());
    }
}
