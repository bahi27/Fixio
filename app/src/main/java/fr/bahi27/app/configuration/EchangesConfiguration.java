package fr.bahi27.app.configuration;

import fr.bahi27.application.messaging.MessagerieService;
import fr.bahi27.application.messaging.ModerationMessagesService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.CentreNotificationsService;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Messagerie par mission, sa moderation et le centre de notifications. */
@Configuration
public class EchangesConfiguration {

  @Bean
  public MessagerieService messagerieService(
      MessageMissionRepository messages,
      ParticipationMission participationMission,
      Transaction transaction,
      NotificationService notificationService) {
    return new MessagerieService(
        messages, participationMission, transaction, notificationService::nouveauMessage);
  }

  @Bean
  public ModerationMessagesService moderationMessagesService(
      MessageMissionRepository messages, Audit audit, Transaction transaction) {
    return new ModerationMessagesService(messages, audit, transaction);
  }

  @Bean
  public CentreNotificationsService centreNotificationsService(
      NotificationRepository notifications,
      PreferencesNotificationRepository preferences,
      Transaction transaction) {
    return new CentreNotificationsService(notifications, preferences, transaction);
  }
}
