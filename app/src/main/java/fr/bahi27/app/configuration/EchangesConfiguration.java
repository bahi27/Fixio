package fr.bahi27.app.configuration;

import fr.bahi27.application.messaging.MessagerieService;
import fr.bahi27.application.messaging.ModerationMessagesService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.CentreNotificationsService;
import fr.bahi27.application.notification.DetailsNotifications;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.OffreRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Messagerie par mission, sa moderation et le centre de notifications. */
@Configuration
public class EchangesConfiguration {

  @Bean
  public MessagerieService messagerieService(
      MessageMissionRepository messages,
      NotificationRepository notifications,
      ParticipationMission participationMission,
      Transaction transaction,
      NotificationService notificationService) {
    return new MessagerieService(
        messages,
        notifications,
        participationMission,
        transaction,
        (destinataire, message) ->
            notificationService.nouveauMessage(
                destinataire, message.getMissionId(), message.getId()));
  }

  @Bean
  public ModerationMessagesService moderationMessagesService(
      MessageMissionRepository messages,
      NotificationRepository notifications,
      Audit audit,
      Transaction transaction) {
    return new ModerationMessagesService(messages, notifications, audit, transaction);
  }

  @Bean
  public CentreNotificationsService centreNotificationsService(
      NotificationRepository notifications,
      MessageMissionRepository messages,
      MissionRepository missions,
      OffreRepository offres,
      DemandeRepository demandes,
      ProfilArtisanRepository profils,
      PreferencesNotificationRepository preferences,
      Transaction transaction) {
    DetailsNotifications details =
        new DetailsNotifications(messages, missions, offres, demandes, profils);
    return new CentreNotificationsService(notifications, details, preferences, transaction);
  }
}
