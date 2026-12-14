package fr.bahi27.app;

import static fr.bahi27.app.support.MissionsDeTest.ARTISAN;
import static fr.bahi27.app.support.MissionsDeTest.dans;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Avis par HTTP : depot apres la fin, note sur les offres, lecture par l'artisan, moderation. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AvisIntegrationTest {

  private static final String NOMBRE_AVIS_DU_PROFIL =
      "SELECT nombre_avis FROM profil_artisan p JOIN avis a ON a.profil_artisan_id = p.id"
          + " WHERE a.id = ?";
  private static final String AUDIT_AVIS_MASQUE =
      "SELECT count(*) FROM journal_audit WHERE action = 'AVIS_MASQUE' AND cible_id = ?";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private MissionsDeTest missions;
  private String client;
  private String artisan;
  private Long demandeId;
  private Long missionId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("avis.client"), "CLIENT", "Clientissime", "Lea", "0600000001");
    artisan =
        comptes.creerArtisan(
            email("avis.artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000002");
    demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void le_client_note_apres_la_fin_et_la_note_apparait_sur_les_offres() throws Exception {
    assertThat(deposer(client, "{\"note\":5}").statusCode()).isEqualTo(400);
    terminer();
    assertThat(lire(client).body()).isEqualTo("{\"avis\":null}");

    HttpResponse<String> depose = deposer(client, "{\"note\":4,\"commentaire\":\"Soigne\"}");

    assertThat(depose.statusCode()).isEqualTo(201);
    assertThat(depose.body()).contains("\"note\":4", "\"commentaire\":\"Soigne\"");
    assertThat(lire(client).body()).contains("\"note\":4");
    assertThat(deposer(client, "{\"note\":3}").statusCode()).isEqualTo(400);
    String offres =
        requetes
            .envoyer("GET", "/api/clients/moi/demandes/" + demandeId + "/offres", null, client)
            .body();
    assertThat(offres).contains("\"noteMoyenne\":4.0", "\"nombreAvis\":1");
  }

  @Test
  void une_note_invalide_ou_un_commentaire_trop_long_sont_refuses() throws Exception {
    terminer();
    assertThat(deposer(client, "{\"note\":0}").statusCode()).isEqualTo(400);
    assertThat(deposer(client, "{\"note\":6}").statusCode()).isEqualTo(400);
    assertThat(deposer(client, "{}").statusCode()).isEqualTo(400);
    String long501 = "a".repeat(501);
    assertThat(deposer(client, "{\"note\":3,\"commentaire\":\"" + long501 + "\"}").statusCode())
        .isEqualTo(400);
  }

  @Test
  void autrui_mauvais_role_et_sans_jeton() throws Exception {
    terminer();
    String intrus = comptes.inscrireEtConnecter(email("avis.intrus"), "CLIENT");
    assertThat(deposer(intrus, "{\"note\":1}").statusCode()).isEqualTo(404);
    assertThat(lire(intrus).statusCode()).isEqualTo(404);
    assertThat(deposer(artisan, "{\"note\":5}").statusCode()).isEqualTo(403);
    assertThat(deposer(null, "{\"note\":5}").statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", "/api/artisans/moi/avis", null, client).statusCode())
        .isEqualTo(403);
    assertThat(requetes.envoyer("GET", "/api/admin/avis", null, client).statusCode())
        .isEqualTo(403);
    assertThat(requetes.envoyer("POST", "/api/admin/avis/1/masquer", null, artisan).statusCode())
        .isEqualTo(403);
  }

  @Test
  void l_artisan_lit_ses_avis_sans_rien_du_client() throws Exception {
    terminer();
    deposer(client, "{\"note\":2,\"commentaire\":\"Retard\"}");

    String recus = requetes.envoyer("GET", "/api/artisans/moi/avis", null, artisan).body();
    assertThat(recus).contains("\"total\":1", "Retard");
    assertThat(recus).doesNotContain("Lea", "Clientissime", "0600000001", "@", "clientId");
    assertThat(
            requetes.envoyer("GET", "/api/artisans/moi/avis?taille=51", null, artisan).statusCode())
        .isEqualTo(400);
  }

  @Test
  void l_admin_masque_un_avis_qui_sort_de_la_note_et_du_profil() throws Exception {
    terminer();
    Long avisId =
        ComptesDeTest.premierId(deposer(client, "{\"note\":2,\"commentaire\":\"Retard\"}").body());
    String admin = comptes.connecterAdministrateur(email("avis.admin"));
    HttpResponse<String> masque =
        requetes.envoyer("POST", "/api/admin/avis/" + avisId + "/masquer", null, admin);
    assertThat(masque.statusCode()).isEqualTo(200);
    assertThat(masque.body()).contains("\"masque\":true");
    assertThat(requetes.envoyer("POST", "/api/admin/avis/999999/masquer", null, admin).statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("GET", "/api/artisans/moi/avis", null, artisan).body())
        .contains("\"total\":0");
    assertThat(requetes.envoyer("GET", "/api/admin/avis", null, admin).body())
        .contains("{\"id\":" + avisId + ",");
    assertThat(compter(NOMBRE_AVIS_DU_PROFIL, avisId)).isZero();
    assertThat(compter(AUDIT_AVIS_MASQUE, avisId)).isEqualTo(1);
  }

  private int compter(String requete, Long avisId) {
    return jdbcTemplate.queryForObject(requete, Integer.class, avisId);
  }

  private HttpResponse<String> deposer(String jeton, String corps) throws Exception {
    return requetes.envoyer("POST", chemin(), corps, jeton);
  }

  private HttpResponse<String> lire(String jeton) throws Exception {
    return requetes.envoyer("GET", chemin(), null, jeton);
  }

  private String chemin() {
    return "/api/clients/moi/missions/" + missionId + "/avis";
  }

  private void terminer() throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(1)).statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
