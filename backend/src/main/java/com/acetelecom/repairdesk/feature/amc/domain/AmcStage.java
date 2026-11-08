package com.acetelecom.repairdesk.feature.amc.domain;

public enum AmcStage {
    ACTIVE,
    EXPIRING,
    RENEWAL_REQUESTED,
    QUOTED,
    ACCEPTED,
    RENEWED,
    LAPSED;

    public String label() {
        return switch (this) {
            case ACTIVE -> "Active";
            case EXPIRING -> "Expiring";
            case RENEWAL_REQUESTED -> "Renewal requested";
            case QUOTED -> "Quoted";
            case ACCEPTED -> "Accepted";
            case RENEWED -> "Renewed";
            case LAPSED -> "Lapsed";
        };
    }
}
