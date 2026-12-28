package fr.bahi27.web.common;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.PageRequete;
import fr.bahi27.domain.common.PageResultat;
import fr.bahi27.domain.notification.Notification;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotification;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.notification.TypeNotification;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Notifications qui n'envoient rien : les emails sont testes dans application et app. */
public final class NotificationsMuettes {

  private NotificationsMuettes() {}

  public static NotificationService pour(
      UtilisateurRepository utilisateurs, ProfilArtisanRepository profils) {
    return new NotificationService(
        utilisateurs,
        profils,
        new AucuneNotification(),
        new AucunePreference(),
        message -> {},
        new LiensApplication("https://site.test"));
  }

  /** Un depot qui accepte tout et ne garde rien. */
  public static NotificationRepository depot() {
    return new AucuneNotification();
  }

  /** Notifications acceptees et oubliees. */
  private static final class AucuneNotification implements NotificationRepository {

    @Override
    public Notification sauvegarder(Notification notification) {
      return notification;
    }

    @Override
    public Optional<Notification> trouverParId(Long id) {
      return Optional.empty();
    }

    @Override
    public PageResultat<Notification> trouverParUtilisateur(Long utilisateurId, PageRequete page) {
      return new PageResultat<>(List.of(), 0);
    }

    @Override
    public long compterNonLues(Long utilisateurId) {
      return 0;
    }

    @Override
    public boolean existeNonLue(Long utilisateurId, TypeNotification type, Long cibleId) {
      return false;
    }

    @Override
    public void marquerToutesLues(Long utilisateurId, Instant maintenant) {
      // rien a marquer
    }

    @Override
    public void supprimerParObjet(TypeNotification type, Long objetId) {
      // rien a supprimer
    }

    @Override
    public void supprimerParUtilisateur(Long utilisateurId) {
      // rien a supprimer
    }
  }

  /** Aucune preference enregistree : valeurs par defaut. */
  private static final class AucunePreference implements PreferencesNotificationRepository {

    @Override
    public Optional<PreferencesNotification> trouverParUtilisateur(Long utilisateurId) {
      return Optional.empty();
    }

    @Override
    public PreferencesNotification sauvegarder(PreferencesNotification preferences) {
      return preferences;
    }

    @Override
    public void supprimerParUtilisateur(Long utilisateurId) {
      // rien a supprimer
    }
  }
}
