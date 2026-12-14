package fr.bahi27.persistence.notification;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PreferenceNotificationSpringData
    extends JpaRepository<PreferenceNotificationEntity, Long> {}
