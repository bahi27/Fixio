package fr.bahi27.application.rgpd;

import fr.bahi27.domain.messaging.MessageMission;
import fr.bahi27.domain.messaging.MessageMissionRepository;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.review.Avis;
import fr.bahi27.domain.review.AvisRepository;
import java.util.List;
import java.util.Optional;

/**
 * Avis, messages, notifications et choix d'emails d'un compte : lus pour l'export, effaces ou
 * anonymises a la suppression. Les notes restent (anonymes) pour la moyenne de l'artisan.
 */
public class EchangesPersonnels {

  /** Echanges exportes : avis donnes (client), avis recus (artisan), messages ecrits, choix. */
  public record Export(
      List<Avis> avisDonnes,
      List<Avis> avisRecus,
      List<MessageMission> messages,
      PreferencesNotification preferences) {}

  private final AvisRepository avis;
  private final MessageMissionRepository messages;
  private final NotificationRepository notifications;
  private final PreferencesNotificationRepository preferences;

  public EchangesPersonnels(
      AvisRepository avis,
      MessageMissionRepository messages,
      NotificationRepository notifications,
      PreferencesNotificationRepository preferences) {
    this.avis = avis;
    this.messages = messages;
    this.notifications = notifications;
    this.preferences = preferences;
  }

  Export lire(Long utilisateurId, Optional<Long> profilArtisanId) {
    List<Avis> recus =
        profilArtisanId
            .map(id -> Pages.toutes(page -> avis.trouverVisiblesParArtisan(id, page)))
            .orElse(List.of());
    return new Export(
        avis.trouverParClient(utilisateurId),
        recus,
        messages.trouverParAuteur(utilisateurId),
        preferences
            .trouverParUtilisateur(utilisateurId)
            .orElseGet(() -> PreferencesNotification.parDefaut(utilisateurId)));
  }

  void anonymiser(Long utilisateurId) {
    for (Avis donne : avis.trouverParClient(utilisateurId)) {
      donne.retirerCommentaire();
      avis.sauvegarder(donne);
    }
    for (MessageMission ecrit : messages.trouverParAuteur(utilisateurId)) {
      ecrit.effacerContenu();
      messages.sauvegarder(ecrit);
    }
    notifications.supprimerParUtilisateur(utilisateurId);
    preferences.supprimerParUtilisateur(utilisateurId);
  }
}
