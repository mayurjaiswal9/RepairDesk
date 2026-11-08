package com.acetelecom.repairdesk.feature.amc.service;

import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.acetelecom.repairdesk.feature.company.CompanyContext;
import com.acetelecom.repairdesk.feature.settings.domain.BusinessSettings;
import com.acetelecom.repairdesk.feature.settings.repository.BusinessSettingsRepository;

/** Tells customers 30, 15, and 7 days before a contract ends, and on the end date. */
@Component
public class AmcReminderJob {

    private static final Logger log = LoggerFactory.getLogger(AmcReminderJob.class);

    private final BusinessSettingsRepository settings;
    private final AmcService amc;

    public AmcReminderJob(BusinessSettingsRepository settings, AmcService amc) {
        this.settings = settings;
        this.amc = amc;
    }

    @Scheduled(cron = "0 15 8 * * *", zone = "Asia/Kolkata")
    public void remind() {
        LocalDate today = LocalDate.now(AmcService.INDIA);
        for (BusinessSettings workshop : settings.findByAmcEnabledTrue()) {
            CompanyContext.set(workshop.getCompanyId());
            try {
                int sent = amc.sendReminders(today);
                if (sent > 0) {
                    log.info("Sent {} annual maintenance reminders", sent);
                }
            } finally {
                CompanyContext.clear();
            }
        }
    }
}
