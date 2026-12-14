package fr.bahi27.domain.notification;

import java.util.Optional;

/** Port de persistance des preferences de notification, une ligne par utilisateur au plus. */
public interface PreferencesNotificationRepository {

  Optional<PreferencesNotification> trouverParUtilisateur(Long utilisateurId);

  PreferencesNotification sauvegarder(PreferencesNotification preferences);

  void supprimerParUtilisateur(Long utilisateurId);
}
