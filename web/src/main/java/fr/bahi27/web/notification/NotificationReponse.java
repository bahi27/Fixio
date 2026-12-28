package fr.bahi27.web.notification;

import fr.bahi27.application.notification.NotificationLue;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;

/**
 * Notification de l'utilisateur connecte. Le site compose la phrase et le lien ; le nom, le prix,
 * le titre, l'extrait et la date sont relus a l'affichage, et absents quand on n'y a pas droit.
 */
public record NotificationReponse(
    Long id,
    TypeNotification type,
    Long cibleId,
    Instant creeLe,
    boolean lue,
    String nom,
    Long prixCentimes,
    String titre,
    String extrait,
    Instant date) {

  public static NotificationReponse depuis(NotificationLue lue) {
    Notification n = lue.notification();
    return new NotificationReponse(
        n.getId(),
        n.getType(),
        n.getCibleId(),
        n.getCreeLe(),
        n.estLue(),
        lue.nom(),
        lue.prixCentimes(),
        lue.titre(),
        lue.extrait(),
        lue.date());
  }

  /** Apres « marquer comme lue » : le site garde les details deja affiches. */
  public static NotificationReponse depuis(Notification notification) {
    return new NotificationReponse(
        notification.getId(),
        notification.getType(),
        notification.getCibleId(),
        notification.getCreeLe(),
        notification.estLue(),
        null,
        null,
        null,
        null,
        null);
  }
}
