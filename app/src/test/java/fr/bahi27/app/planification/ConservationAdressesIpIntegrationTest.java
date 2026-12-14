package fr.bahi27.app.planification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Conservation par defaut de 90 jours, appliquee par la tache planifiee sur la vraie base. */
@SpringBootTest
@Testcontainers
class ConservationAdressesIpIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private ConservationAdressesIpPlanifiee tache;
  @Autowired private JdbcTemplate jdbcTemplate;

  @Test
  void les_adresses_ip_de_plus_de_90_jours_sont_oubliees_et_les_recentes_gardees() {
    inserer(91, "203.0.113.91");
    inserer(89, "203.0.113.89");

    tache.appliquer();

    assertThat(
            jdbcTemplate.queryForList(
                "SELECT coalesce(adresse_ip, 'oubliee') FROM journal_audit"
                    + " WHERE cible_id = 424242 ORDER BY cree_le",
                String.class))
        .containsExactly("oubliee", "203.0.113.89");
  }

  @Test
  void la_tache_tourne_une_fois_par_jour() throws Exception {
    Scheduled planification =
        ConservationAdressesIpPlanifiee.class
            .getMethod("declencher")
            .getAnnotation(Scheduled.class);

    assertThat(planification.fixedDelayString())
        .isEqualTo("${bahi27.audit.purge-ip-delai-ms:86400000}");
  }

  private void inserer(int joursAvant, String adresseIp) {
    jdbcTemplate.update(
        "INSERT INTO journal_audit (acteur_id, action, cible, cible_id, adresse_ip, cree_le)"
            + " VALUES (1, 'UTILISATEUR_SUSPENDU', 'UTILISATEUR', 424242, ?,"
            + " now() - make_interval(days => ?))",
        adresseIp,
        joursAvant);
  }
}
