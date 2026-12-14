package fr.bahi27.application.notification;

import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Preferences en memoire, une par compte. */
public class FakePreferencesNotificationRepository implements PreferencesNotificationRepository {

  private final Map<Long, PreferencesNotification> parCompte = new HashMap<>();

  @Override
  public Optional<PreferencesNotification> trouverParUtilisateur(Long utilisateurId) {
    return Optional.ofNullable(parCompte.get(utilisateurId));
  }

  @Override
  public PreferencesNotification sauvegarder(PreferencesNotification preferences) {
    parCompte.put(preferences.getUtilisateurId(), preferences);
    return preferences;
  }

  @Override
  public void supprimerParUtilisateur(Long utilisateurId) {
    parCompte.remove(utilisateurId);
  }
}
