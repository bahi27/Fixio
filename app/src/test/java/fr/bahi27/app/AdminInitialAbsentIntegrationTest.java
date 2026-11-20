package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.user.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Sans variables d'environnement, aucun administrateur n'est cree. */
@SpringBootTest
@Testcontainers
class AdminInitialAbsentIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private UtilisateurRepository utilisateurRepository;

  @Test
  void aucun_administrateur_n_est_cree_sans_variables_d_environnement() {
    assertThat(utilisateurRepository.trouverParEmail("admin.initial@exemple.fr")).isEmpty();
    assertThat(utilisateurRepository.trouverParEmail("admin@exemple.fr")).isEmpty();
  }
}
