package com.acetelecom.repairdesk.feature.notification.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.acetelecom.repairdesk.feature.notification.domain.UserAlertPreference;

public interface UserAlertPreferenceRepository extends JpaRepository<UserAlertPreference, UUID> {

    List<UserAlertPreference> findByUserId(UUID userId);

    Optional<UserAlertPreference> findByUserIdAndCategory(UUID userId, String category);
}
