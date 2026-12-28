package fr.bahi27.application.notification;

import fr.bahi27.domain.notification.Notification;
import java.time.Instant;

/**
 * Une notification et ce qu'elle montre, relu au moment de l'afficher : le nom de l'artisan, le
 * prix, le titre de la demande, un extrait du message, la date du rendez-vous. Chaque detail est
 * absent quand le lecteur n'y a pas droit ou qu'il n'existe plus.
 */
public record NotificationLue(
    Notification notification,
    String nom,
    Long prixCentimes,
    String titre,
    String extrait,
    Instant date) {

  static NotificationLue seule(Notification notification) {
    return new NotificationLue(notification, null, null, null, null, null);
  }
}
