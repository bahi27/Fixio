package fr.bahi27.app.configuration;

import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.user.AdresseRepository;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import fr.bahi27.security.user.BCryptPasswordHasher;
import fr.bahi27.security.user.JetonServiceOpaque;
import fr.bahi27.web.common.AuthentificationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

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
      UtilisateurRepository utilisateurRepository, PasswordHasher passwordHasher) {
    return new InscriptionService(utilisateurRepository, passwordHasher);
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
  public AdresseService adresseService(AdresseRepository adresseRepository) {
    return new AdresseService(adresseRepository);
  }

  @Bean
  public AuthentificationService authentificationService(
      UtilisateurRepository utilisateurRepository,
      JetonRepository jetonRepository,
      JetonService jetonService) {
    return new AuthentificationService(utilisateurRepository, jetonRepository, jetonService);
  }

  /** Toutes les routes /api/ exigent un jeton, sauf l'inscription et la connexion. */
  @Bean
  public FilterRegistrationBean<AuthentificationFilter> filtreAuthentification(
      AuthentificationService authentificationService, ObjectMapper objectMapper) {
    FilterRegistrationBean<AuthentificationFilter> enregistrement =
        new FilterRegistrationBean<>(
            new AuthentificationFilter(authentificationService, objectMapper));
    enregistrement.addUrlPatterns("/api/*");
    return enregistrement;
  }
}
