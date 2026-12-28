package fr.bahi27.app.configuration;

import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.user.ChangementEmailService;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.EmissionJetonCourriel;
import fr.bahi27.application.user.MotDePasseOublieService;
import fr.bahi27.application.user.PhotoProfilService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.Courriel;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.notification.NotificationRepository;
import fr.bahi27.domain.notification.PreferencesNotificationRepository;
import fr.bahi27.domain.user.JetonCourrielRepository;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import fr.bahi27.storage.request.LocalFileStorage;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Services des emails du compte : confirmation d'adresse, mot de passe oublie, notifications. */
@Configuration
public class CompteConfiguration {

  /** Les liens des emails pointent vers la premiere origine autorisee (le site web). */
  @Bean
  public LiensApplication liensApplication(
      @Value("${bahi27.securite.origines-autorisees}") String origines) {
    return new LiensApplication(OriginesAutorisees.lire(origines).getFirst());
  }

  @Bean
  public EmissionJetonCourriel emissionJetonCourriel(
      JetonCourrielRepository jetonCourrielRepository, JetonService jetonService) {
    return new EmissionJetonCourriel(jetonCourrielRepository, jetonService);
  }

  @Bean
  public ConfirmationEmailService confirmationEmailService(
      UtilisateurRepository utilisateurRepository,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    return new ConfirmationEmailService(
        utilisateurRepository, emission, courriel, liens, transaction);
  }

  @Bean
  public ChangementEmailService changementEmailService(
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    return new ChangementEmailService(
        utilisateurRepository, passwordHasher, emission, courriel, liens, transaction);
  }

  @Bean
  public MotDePasseOublieService motDePasseOublieService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher,
      EmissionJetonCourriel emission,
      Courriel courriel,
      LiensApplication liens,
      Transaction transaction) {
    return new MotDePasseOublieService(
        utilisateurRepository,
        jetonRepository,
        passwordHasher,
        emission,
        courriel,
        liens,
        transaction);
  }

  @Bean
  public NotificationService notificationService(
      UtilisateurRepository utilisateurRepository,
      ProfilArtisanRepository profilArtisanRepository,
      NotificationRepository notificationRepository,
      PreferencesNotificationRepository preferencesRepository,
      Courriel courriel,
      LiensApplication liens) {
    return new NotificationService(
        utilisateurRepository,
        profilArtisanRepository,
        notificationRepository,
        preferencesRepository,
        courriel,
        liens);
  }

  @Bean
  public PhotoProfilService photoProfilService(
      UtilisateurRepository utilisateurRepository,
      Antivirus antivirus,
      Transaction transaction,
      @Value("${bahi27.profil.photos.dossier}") String dossier) {
    return new PhotoProfilService(
        utilisateurRepository, new LocalFileStorage(Path.of(dossier)), antivirus, transaction);
  }
}
