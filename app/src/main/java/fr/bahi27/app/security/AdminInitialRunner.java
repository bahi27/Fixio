package fr.bahi27.app.security;

import fr.bahi27.application.user.AdminInitialService;
import fr.bahi27.domain.common.RegleMetierException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cree le compte administrateur initial au demarrage.
 *
 * <p>Les identifiants viennent de l'environnement ; sans eux aucun ADMIN n'est cree. Ni l'email ni
 * le mot de passe n'apparaissent dans les logs.
 */
@Component
public class AdminInitialRunner implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(AdminInitialRunner.class);

  private final AdminInitialService adminInitialService;
  private final String email;
  private final String motDePasse;

  public AdminInitialRunner(
      AdminInitialService adminInitialService,
      @Value("${bahi27.securite.admin-initial.email:}") String email,
      @Value("${bahi27.securite.admin-initial.mot-de-passe:}") String motDePasse) {
    this.adminInitialService = adminInitialService;
    this.email = email;
    this.motDePasse = motDePasse;
  }

  @Override
  public void run(ApplicationArguments arguments) {
    try {
      boolean cree =
          adminInitialService.creerSiAbsent(email, motDePasse).map(admin -> true).orElse(false);
      if (cree) {
        log.info("Compte administrateur initial cree");
      } else if (!email.isBlank() && !motDePasse.isBlank()) {
        log.info("Compte administrateur initial deja present, rien a faire");
      } else {
        log.info("Aucun compte administrateur initial configure");
      }
    } catch (RegleMetierException e) {
      log.error("Compte administrateur initial refuse : {}", e.getMessage());
    }
  }
}
