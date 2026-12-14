package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.common.Acteur;
import fr.bahi27.domain.common.ActionAudit;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.EvenementAudit;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Consultation du journal : ADMIN seulement, filtres et pagination bornee. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminAuditIntegrationTest {

  private static final String JOURNAL = "/api/admin/audit";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private Audit audit;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void l_administrateur_filtre_le_journal() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.journal@exemple.fr");
    Instant date = Instant.parse("2026-12-10T09:00:00Z");
    audit.enregistrer(
        EvenementAudit.nouveau(
            new Acteur(77L, "192.0.2.10"), ActionAudit.DEMANDE_MASQUEE, 4242L, "spam", date));
    audit.enregistrer(
        EvenementAudit.nouveau(Acteur.systeme(), ActionAudit.DOCUMENT_PURGE, 4243L, null, date));

    HttpResponse<String> filtre =
        requetes.envoyer(
            "GET",
            JOURNAL
                + "?action=DEMANDE_MASQUEE&cible=DEMANDE&cibleId=4242&acteurId=77"
                + "&depuis=2026-12-10T00:00:00Z&jusqua=2026-12-11T00:00:00Z",
            null,
            admin);

    assertThat(filtre.statusCode()).isEqualTo(200);
    assertThat(filtre.body())
        .contains("\"total\":1", "\"adresseIp\":\"192.0.2.10\"", "\"detail\":\"spam\"")
        .doesNotContain("DOCUMENT_PURGE");
  }

  @Test
  void le_journal_est_reserve_a_l_administrateur_et_borne() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.journal.borne@exemple.fr");
    String client = comptes.inscrireEtConnecter("client.journal@exemple.fr", "CLIENT");
    String artisan = comptes.inscrireEtConnecter("artisan.journal@exemple.fr", "ARTISAN");

    assertThat(requetes.envoyer("GET", JOURNAL, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", JOURNAL, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", JOURNAL, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", JOURNAL, null, admin).body()).contains("\"taille\":20");
    assertThat(statut(JOURNAL + "?taille=51", admin)).isEqualTo(400);
    assertThat(statut(JOURNAL + "?action=RIEN", admin)).isEqualTo(400);
    assertThat(statut(JOURNAL + "?depuis=hier", admin)).isEqualTo(400);
    assertThat(statut(JOURNAL + "?depuis=2026-12-10T00:00:00Z&jusqua=2026-12-09T00:00:00Z", admin))
        .isEqualTo(400);
  }

  @Test
  void le_journal_ne_se_modifie_pas_par_l_api() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.journal.immuable@exemple.fr");

    assertThat(requetes.envoyer("DELETE", JOURNAL, null, admin).statusCode()).isEqualTo(405);
    assertThat(requetes.envoyer("PUT", JOURNAL, "{}", admin).statusCode()).isEqualTo(405);
  }

  private int statut(String chemin, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin, null, jeton).statusCode();
  }
}
