package com.acetelecom.repairdesk.feature.notification.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.common.error.ApiException;
import com.acetelecom.repairdesk.common.error.ErrorCode;
import com.acetelecom.repairdesk.feature.notification.domain.AlertCategory;
import com.acetelecom.repairdesk.feature.notification.domain.UserAlertPreference;
import com.acetelecom.repairdesk.feature.notification.dto.AlertPreferenceRequest;
import com.acetelecom.repairdesk.feature.notification.dto.AlertPreferenceResponse;
import com.acetelecom.repairdesk.feature.notification.dto.AlertPreferencesResponse;
import com.acetelecom.repairdesk.feature.notification.repository.UserAlertPreferenceRepository;
import com.acetelecom.repairdesk.feature.user.domain.Role;
import com.acetelecom.repairdesk.security.CurrentUser;

@Service
public class UserAlertPreferenceService {

    private final UserAlertPreferenceRepository preferences;
    private final CurrentUser currentUser;

    public UserAlertPreferenceService(UserAlertPreferenceRepository preferences, CurrentUser currentUser) {
        this.preferences = preferences;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public AlertPreferencesResponse current() {
        requireOffice();
        return response(preferences.findByUserId(currentUser.get().id()));
    }

    @Transactional
    public AlertPreferencesResponse replace(List<AlertPreferenceRequest> items) {
        requireOffice();
        UUID userId = currentUser.get().id();
        Map<AlertCategory, AlertPreferenceRequest> incoming = new EnumMap<>(AlertCategory.class);
        if (items != null) {
            for (AlertPreferenceRequest item : items) {
                if (item == null) {
                    continue;
                }
                AlertCategory category = AlertCategory.find(item.key())
                        .orElseThrow(() -> new ApiException(ErrorCode.VALIDATION_ERROR, "Unknown alert category"));
                incoming.put(category, item);
            }
        }
        for (AlertCategory category : AlertCategory.values()) {
            AlertPreferenceRequest item = incoming.get(category);
            boolean push = item != null && Boolean.TRUE.equals(item.mobilePush());
            boolean sms = item != null && Boolean.TRUE.equals(item.sms());
            save(userId, category, push, sms);
        }
        return response(preferences.findByUserId(userId));
    }

    /** Phone popup for this person. Missing rows stay off. */
    @Transactional(readOnly = true)
    public boolean pushEnabled(UUID userId, AlertCategory category) {
        if (userId == null || category == null) {
            return false;
        }
        return preferences.findByUserIdAndCategory(userId, category.name())
                .map(UserAlertPreference::isChannelPush)
                .orElse(false);
    }

    private void save(UUID userId, AlertCategory category, boolean push, boolean sms) {
        UserAlertPreference row = preferences.findByUserIdAndCategory(userId, category.name())
                .orElseGet(UserAlertPreference::new);
        row.setUserId(userId);
        row.setCategory(category.name());
        row.setChannelPush(push);
        row.setChannelSms(sms);
        row.setUpdatedAt(Instant.now());
        preferences.save(row);
    }

    private AlertPreferencesResponse response(List<UserAlertPreference> rows) {
        Map<String, UserAlertPreference> byKey = new java.util.HashMap<>();
        if (rows != null) {
            for (UserAlertPreference row : rows) {
                byKey.put(row.getCategory(), row);
            }
        }
        List<AlertPreferenceResponse> categories = new ArrayList<>();
        for (AlertCategory category : AlertCategory.values()) {
            UserAlertPreference row = byKey.get(category.name());
            categories.add(new AlertPreferenceResponse(
                    category.name(),
                    category.label(),
                    category.description(),
                    row != null && row.isChannelPush(),
                    row != null && row.isChannelSms()));
        }
        return new AlertPreferencesResponse(false, categories);
    }

    private void requireOffice() {
        String role = currentUser.get().role();
        if (!Role.ADMIN.name().equals(role) && !Role.STAFF.name().equals(role)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Alert choices are for admin and staff");
        }
    }
}
