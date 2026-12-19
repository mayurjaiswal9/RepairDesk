package com.acetelecom.repairdesk.feature.notification.dto;

import java.util.List;

public record AlertPreferencesResponse(boolean smsAvailable, List<AlertPreferenceResponse> categories) {
}
