package fr.bahi27.persistence.notification;

import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PreferencesNotificationRepositoryJpa implements PreferencesNotificationRepository {

  private final PreferenceNotificationSpringData springData;

  public PreferencesNotificationRepositoryJpa(PreferenceNotificationSpringData springData) {
    this.springData = springData;
  }

  @Override
  public Optional<PreferencesNotification> trouverParUtilisateur(Long utilisateurId) {
    return springData
        .findById(utilisateurId)
        .map(
            e ->
                new PreferencesNotification(
                    e.getUtilisateurId(),
                    e.isCourrielOffres(),
                    e.isCourrielMessages(),
                    e.isCourrielMissions(),
                    e.getModifieLe()));
  }

  @Override
  public PreferencesNotification sauvegarder(PreferencesNotification p) {
    springData.save(
        new PreferenceNotificationEntity(
            p.getUtilisateurId(),
            p.isCourrielOffres(),
            p.isCourrielMessages(),
            p.isCourrielMissions(),
            p.getModifieLe()));
    return p;
  }

  @Override
  @Transactional
  public void supprimerParUtilisateur(Long utilisateurId) {
    springData.deleteById(utilisateurId);
  }
}
