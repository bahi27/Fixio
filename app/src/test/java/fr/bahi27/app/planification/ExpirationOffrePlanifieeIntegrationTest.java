package fr.bahi27.app.planification;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** La tache planifiee expire les offres echues en base ; sans profil, delai par defaut. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ExpirationOffrePlanifieeIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private ExpirationOffrePlanifiee tache;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void une_offre_echue_passe_a_expiree_et_les_autres_ne_bougent_pas() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    DemandesDeTest demandes = new DemandesDeTest(requetes, comptes);
    Long specialiteId = comptes.specialite(0);
    String client = comptes.inscrireEtConnecter("expiration.client@exemple.fr", "CLIENT");
    Long demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", "1 rue A");
    String premier = comptes.creerArtisan("expiration.a@exemple.fr", specialiteId, true);
    String second = comptes.creerArtisan("expiration.b@exemple.fr", specialiteId, true);
    Long echue = proposer(requetes, premier, demandeId);
    Long valable = proposer(requetes, second, demandeId);
    jdbcTemplate.update(
        "UPDATE offre SET date_expiration = ? WHERE id = ?",
        Timestamp.from(Instant.now().minusSeconds(60)),
        echue);

    tache.expirer();

    assertThat(statut(echue)).isEqualTo("EXPIREE");
    assertThat(statut(valable)).isEqualTo("EN_ATTENTE");
    HttpResponse<String> acceptation =
        requetes.envoyer(
            "POST",
            DemandesDeTest.DEMANDES + "/" + demandeId + "/offres/" + echue + "/acceptation",
            null,
            client);
    assertThat(acceptation.statusCode()).isEqualTo(400);
  }

  @Test
  void la_tache_est_planifiee_avec_un_delai_configurable() throws Exception {
    Scheduled planification =
        ExpirationOffrePlanifiee.class.getMethod("declencher").getAnnotation(Scheduled.class);

    assertThat(planification.fixedDelayString())
        .isEqualTo("${bahi27.offres.expiration-delai-ms:600000}");
  }

  private Long proposer(RequetesHttp requetes, String jeton, Long demandeId) throws Exception {
    String corps =
        """
        {"prixProposeCentimes":1000,"description":null,"dureeEstimeeHeures":1.0,
         "dateExpiration":"%s"}
        """
            .formatted(Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS));
    HttpResponse<String> reponse =
        requetes.envoyer(
            "POST", "/api/artisans/moi/demandes/" + demandeId + "/offres", corps, jeton);
    assertThat(reponse.statusCode()).isEqualTo(201);
    return ComptesDeTest.premierId(reponse.body());
  }

  private String statut(Long offreId) {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM offre WHERE id = ?", String.class, offreId);
  }
}
