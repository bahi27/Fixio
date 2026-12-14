package fr.bahi27.application.notification;

import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.user.UtilisateurRepository;

/** Fabrique des services de notification pour les tests des autres cas d'usage. */
public final class NotificationsDeTest {

  public static final LiensApplication LIENS = new LiensApplication("https://fixio.test/");

  private NotificationsDeTest() {}

  public static NotificationService avec(
      UtilisateurRepository utilisateurs, ProfilArtisanRepository profils, FauxCourriel courriel) {
    return new NotificationService(utilisateurs, profils, courriel, LIENS);
  }
}
