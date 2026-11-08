package com.acetelecom.repairdesk.feature.amc.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.amc.domain.AmcReminder;

public interface AmcReminderRepository extends JpaRepository<AmcReminder, AmcReminder.Key> {
}
