package fr.bahi27.web.common;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.user.UtilisateurRepository;

/** Notifications qui n'envoient rien : les emails sont testes dans application et app. */
public final class NotificationsMuettes {

  private NotificationsMuettes() {}

  public static NotificationService pour(
      UtilisateurRepository utilisateurs, ProfilArtisanRepository profils) {
    return new NotificationService(
        utilisateurs, profils, message -> {}, new LiensApplication("https://fixio.test"));
  }
}
