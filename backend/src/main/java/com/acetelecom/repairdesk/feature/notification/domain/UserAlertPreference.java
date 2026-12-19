package com.acetelecom.repairdesk.feature.notification.domain;

import java.util.UUID;

import org.hibernate.annotations.Filter;

import com.acetelecom.repairdesk.common.domain.TenantEntity;
import com.acetelecom.repairdesk.feature.company.CompanyFilters;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_alert_preferences", uniqueConstraints = @UniqueConstraint(
        name = "ux_user_alert_preferences_user_category",
        columnNames = {"user_id", "category"}))
@Filter(name = CompanyFilters.NAME, condition = CompanyFilters.CONDITION)
@Getter
@Setter
@NoArgsConstructor
public class UserAlertPreference extends TenantEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "channel_push", nullable = false)
    private boolean channelPush;

    @Column(name = "channel_sms", nullable = false)
    private boolean channelSms;
}
