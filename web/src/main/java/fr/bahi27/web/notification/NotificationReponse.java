package fr.bahi27.web.notification;

import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.TypeNotification;
import java.time.Instant;

/** Notification de l'utilisateur connecte : le site compose le libelle et le lien. */
public record NotificationReponse(
    Long id, TypeNotification type, Long cibleId, Instant creeLe, boolean lue) {

  public static NotificationReponse depuis(Notification notification) {
    return new NotificationReponse(
        notification.getId(),
        notification.getType(),
        notification.getCibleId(),
        notification.getCreeLe(),
        notification.estLue());
  }
}
