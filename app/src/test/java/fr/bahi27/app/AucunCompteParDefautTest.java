package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Aucun utilisateur Spring par defaut : le seul chemin d'authentification est notre filtre a jeton.
 *
 * <p>L'auto-configuration de Spring Boot creerait sinon un compte "user" avec un mot de passe
 * genere et l'ecrirait dans les journaux au demarrage.
 */
@SpringBootTest
@Testcontainers
class AucunCompteParDefautTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private ApplicationContext contexte;

  @Test
  void aucun_service_d_utilisateurs_par_defaut_n_est_cree() {
    assertThat(contexte.getBeansOfType(UserDetailsService.class)).isEmpty();
  }
}
