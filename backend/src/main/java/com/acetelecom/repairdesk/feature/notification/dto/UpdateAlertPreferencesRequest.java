package com.acetelecom.repairdesk.feature.notification.dto;

import java.util.List;

public record UpdateAlertPreferencesRequest(List<AlertPreferenceRequest> categories) {
}
