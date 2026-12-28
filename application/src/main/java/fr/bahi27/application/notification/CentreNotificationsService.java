package fr.bahi27.application.notification;

import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.common.RessourceIntrouvableException;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import java.time.Instant;

/** Notifications de l'utilisateur connecte et ses choix d'emails. */
public class CentreNotificationsService {

  private final NotificationRepository notifications;
  private final DetailsNotifications details;
  private final PreferencesNotificationRepository preferences;
  private final Transaction transaction;

  public CentreNotificationsService(
      NotificationRepository notifications,
      DetailsNotifications details,
      PreferencesNotificationRepository preferences,
      Transaction transaction) {
    this.notifications = notifications;
    this.details = details;
    this.preferences = preferences;
    this.transaction = transaction;
  }

  /** Chaque notification est completee au moment de la lire, avec les droits du lecteur. */
  public PageResultat<NotificationLue> lister(Long utilisateurId, PageRequete page) {
    return transaction.executer(
        () -> {
          PageResultat<Notification> trouvees =
              notifications.trouverParUtilisateur(utilisateurId, page);
          return new PageResultat<>(
              details.detailler(utilisateurId, trouvees.elements()), trouvees.total());
        });
  }

  public long compterNonLues(Long utilisateurId) {
    return transaction.executer(() -> notifications.compterNonLues(utilisateurId));
  }

  /** La notification d'un autre compte est introuvable, comme une notification absente. */
  public Notification marquerLue(Long utilisateurId, Long notificationId) {
    return transaction.executer(
        () -> {
          Notification notification =
              notifications
                  .trouverParId(notificationId)
                  .filter(n -> n.getUtilisateurId().equals(utilisateurId))
                  .orElseThrow(() -> new RessourceIntrouvableException("Notification introuvable"));
          notification.marquerLue(Instant.now());
          return notifications.sauvegarder(notification);
        });
  }

  public void toutMarquerLu(Long utilisateurId) {
    transaction.executer(
        () -> {
          notifications.marquerToutesLues(utilisateurId, Instant.now());
          return null;
        });
  }

  /** Sans choix enregistre, tous les emails sont actives. */
  public PreferencesNotification lirePreferences(Long utilisateurId) {
    return transaction.executer(
        () ->
            preferences
                .trouverParUtilisateur(utilisateurId)
                .orElseGet(() -> PreferencesNotification.parDefaut(utilisateurId)));
  }

  public PreferencesNotification choisir(
      Long utilisateurId, boolean offres, boolean messages, boolean missions) {
    return transaction.executer(
        () -> {
          PreferencesNotification choix = lirePreferences(utilisateurId);
          choix.choisir(offres, messages, missions, Instant.now());
          return preferences.sauvegarder(choix);
        });
  }
}
