package com.acetelecom.repairdesk.feature.notification.dto;

public record AlertPreferenceResponse(
        String key,
        String label,
        String description,
        boolean mobilePush,
        boolean sms) {
}
