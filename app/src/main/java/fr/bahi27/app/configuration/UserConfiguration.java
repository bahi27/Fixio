package fr.bahi27.app.configuration;

import fr.bahi27.application.user.AdminInitialService;
import fr.bahi27.application.user.AdministrationUtilisateurService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.application.user.MotDePasseService;
import fr.bahi27.application.user.NettoyageJetonService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.AdresseRepository;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import fr.bahi27.security.user.BCryptPasswordHasher;
import fr.bahi27.security.user.JetonServiceOpaque;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les services du domaine user avec leurs implementations concretes. */
@Configuration
public class UserConfiguration {

  @Bean
  public PasswordHasher passwordHasher() {
    return new BCryptPasswordHasher();
  }

  @Bean
  public JetonService jetonService() {
    return new JetonServiceOpaque();
  }

  @Bean
  public InscriptionService inscriptionService(
      UtilisateurRepository utilisateurRepository,
      PasswordHasher passwordHasher,
      ConfirmationEmailService confirmationEmailService) {
    return new InscriptionService(utilisateurRepository, passwordHasher, confirmationEmailService);
  }

  @Bean
  public ConnexionService connexionService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher,
      JetonService jetonService) {
    return new ConnexionService(
        utilisateurRepository, jetonRepository, passwordHasher, jetonService);
  }

  @Bean
  public ProfilService profilService(
      UtilisateurRepository utilisateurRepository, JetonRepository jetonRepository) {
    return new ProfilService(utilisateurRepository, jetonRepository);
  }

  @Bean
  public AdministrationUtilisateurService administrationUtilisateurService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      Audit audit,
      Transaction transaction) {
    return new AdministrationUtilisateurService(
        utilisateurRepository, jetonRepository, audit, transaction);
  }

  @Bean
  public AdresseService adresseService(AdresseRepository adresseRepository) {
    return new AdresseService(adresseRepository);
  }

  @Bean
  public MotDePasseService motDePasseService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      PasswordHasher passwordHasher) {
    return new MotDePasseService(utilisateurRepository, jetonRepository, passwordHasher);
  }

  @Bean
  public NettoyageJetonService nettoyageJetonService(
      JetonRepository jetonRepository, InvitationArtisanRepository invitationRepository) {
    return new NettoyageJetonService(jetonRepository, invitationRepository);
  }

  @Bean
  public AdminInitialService adminInitialService(
      UtilisateurRepository utilisateurRepository, PasswordHasher passwordHasher) {
    return new AdminInitialService(utilisateurRepository, passwordHasher);
  }

  @Bean
  public AuthentificationService authentificationService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      JetonService jetonService) {
    return new AuthentificationService(utilisateurRepository, jetonRepository, jetonService);
  }
}
