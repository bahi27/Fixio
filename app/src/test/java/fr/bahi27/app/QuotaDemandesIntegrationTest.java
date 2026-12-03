package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Un client garde au plus 20 demandes ouvertes : au-dela, 429 avec Retry-After. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class QuotaDemandesIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void la_vingt_et_unieme_demande_est_refusee_puis_acceptee_apres_une_annulation()
      throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    DemandesDeTest demandes = new DemandesDeTest(requetes, comptes);
    String client = comptes.inscrireEtConnecter("quota@exemple.fr", "CLIENT");
    Long specialiteId = comptes.specialite(0);
    Long premiere = demandes.creerEtPublier(client, specialiteId, "Demande 1", "1 rue A");
    for (int numero = 2; numero <= 20; numero++) {
      demandes.creer(client, specialiteId, "Demande " + numero, "1 rue A");
    }
    Long adresseId = comptes.ajouterAdresse(client, "2 rue B", "69001", "Lyon");

    HttpResponse<String> refus = creer(requetes, client, specialiteId, adresseId);

    assertThat(refus.statusCode()).isEqualTo(429);
    assertThat(refus.headers().firstValue("Retry-After")).hasValue("3600");
    assertThat(refus.body()).contains("20 demandes ouvertes");
    requetes.envoyer(
        "POST", DemandesDeTest.DEMANDES + "/" + premiere + "/annulation", null, client);
    assertThat(creer(requetes, client, specialiteId, adresseId).statusCode()).isEqualTo(201);
  }

  private static HttpResponse<String> creer(
      RequetesHttp requetes, String jeton, Long specialiteId, Long adresseId) throws Exception {
    String corps =
        """
        {"specialiteId":%d,"adresseId":%d,"titre":"De trop","description":"Description",
         "budgetMinCentimes":10000,"budgetMaxCentimes":30000,"urgence":"NORMALE",
         "dateInterventionSouhaitee":"%s"}
        """
            .formatted(specialiteId, adresseId, Instant.now().plus(5, ChronoUnit.DAYS));
    return requetes.envoyer("POST", DemandesDeTest.DEMANDES, corps, jeton);
  }
}
