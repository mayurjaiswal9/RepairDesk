package com.acetelecom.repairdesk.feature.notification.controller;

import java.util.List;

import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.acetelecom.repairdesk.feature.notification.dto.AlertPreferencesResponse;
import com.acetelecom.repairdesk.feature.notification.dto.UpdateAlertPreferencesRequest;
import com.acetelecom.repairdesk.feature.notification.service.UserAlertPreferenceService;

@RestController
@RequestMapping("/me/alert-preferences")
public class AlertPreferenceController {

    private final UserAlertPreferenceService preferences;

    public AlertPreferenceController(UserAlertPreferenceService preferences) {
        this.preferences = preferences;
    }

    @GetMapping
    @Secured({"ROLE_ADMIN", "ROLE_STAFF"})
    public AlertPreferencesResponse get() {
        return preferences.current();
    }

    @PutMapping
    @Secured({"ROLE_ADMIN", "ROLE_STAFF"})
    public AlertPreferencesResponse save(@RequestBody UpdateAlertPreferencesRequest body) {
        return preferences.replace(body == null ? List.of() : body.categories());
    }
}
