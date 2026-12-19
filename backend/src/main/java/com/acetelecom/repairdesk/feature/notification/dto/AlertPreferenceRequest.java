package com.acetelecom.repairdesk.feature.notification.dto;

public record AlertPreferenceRequest(String key, Boolean mobilePush, Boolean sms) {
}
