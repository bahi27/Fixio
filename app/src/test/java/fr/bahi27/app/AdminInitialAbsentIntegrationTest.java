package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** En developpement, les variables vides de .env.example ne creent aucun administrateur. */
@SpringBootTest(properties = {"BAHI27_ADMIN_EMAIL=", "BAHI27_ADMIN_MOT_DE_PASSE="})
@ActiveProfiles("dev")
@Testcontainers
class AdminInitialAbsentIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void aucun_administrateur_n_est_cree_sans_variables_d_environnement() {
    assertThat(jdbcTemplate.queryForObject("select count(*) from utilisateur", Long.class))
        .isZero();
  }
}
