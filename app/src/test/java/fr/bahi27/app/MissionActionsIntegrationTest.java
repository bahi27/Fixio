package fr.bahi27.app;

import static fr.bahi27.app.support.MissionsDeTest.ARTISAN;
import static fr.bahi27.app.support.MissionsDeTest.CLIENT;
import static fr.bahi27.app.support.MissionsDeTest.dans;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.DemandesDeTest;
import fr.bahi27.app.support.MissionsDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.util.List;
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

/** Planifier, demarrer, terminer et annuler une mission, par HTTP et sans profil. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MissionActionsIntegrationTest {

  private static final List<String> ACTIONS = List.of("demarrage", "fin", "annulation");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private ComptesDeTest comptes;
  private MissionsDeTest missions;
  private String client;
  private String artisan;
  private Long demandeId;
  private Long missionId;

  @BeforeEach
  void preparer() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    missions = new MissionsDeTest(requetes);
    Long specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("secret.client"), "CLIENT", "Clientissime", "Lea", "0600000001");
    artisan =
        comptes.creerArtisan(
            email("secret.artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000002");
    demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void l_artisan_planifie_replanifie_demarre_et_termine() throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(2)).statusCode()).isEqualTo(200);
    HttpResponse<String> replanifiee = missions.planifier(artisan, missionId, dans(3));
    HttpResponse<String> demarree = missions.agir(ARTISAN, artisan, missionId, "demarrage");
    assertThat(statutDemande()).isEqualTo("ATTRIBUEE");
    HttpResponse<String> terminee = missions.agir(ARTISAN, artisan, missionId, "fin");

    assertThat(replanifiee.body())
        .contains(
            "\"statut\":\"PLANIFIEE\"",
            "\"datePlanifiee\":\"" + dans(3).toString().substring(0, 10));
    assertThat(demarree.body()).contains("\"statut\":\"EN_COURS\"");
    assertThat(terminee.statusCode()).isEqualTo(200);
    assertThat(terminee.body()).contains("\"statut\":\"TERMINEE\"", "\"prixFinalCentimes\":45000");
    assertThat(statutDemande()).isEqualTo("TERMINEE");
    for (HttpResponse<String> reponse : List.of(replanifiee, demarree, terminee)) {
      verifierSansFuite(reponse);
    }
  }

  @Test
  void les_transitions_interdites_repondent_400_et_ne_changent_rien() throws Exception {
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(400);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(400);
    assertThat(statutMission()).isEqualTo("PLANIFIEE");

    missions.planifier(artisan, missionId, dans(2));
    missions.agir(ARTISAN, artisan, missionId, "demarrage");
    assertThat(missions.planifier(artisan, missionId, dans(4)).statusCode()).isEqualTo(400);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(400);
    assertThat(missions.agir(CLIENT, client, missionId, "annulation").statusCode()).isEqualTo(400);
    assertThat(statutMission()).isEqualTo("EN_COURS");

    missions.agir(ARTISAN, artisan, missionId, "fin");
    verifierQuePlusRienNeChange("TERMINEE", "TERMINEE");
  }

  @Test
  void une_date_absente_ou_passee_est_refusee() throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(-1)).statusCode()).isEqualTo(400);
    assertThat(
            new RequetesHttp(port)
                .envoyer("PUT", ARTISAN + "/" + missionId + "/planification", "{}", artisan)
                .statusCode())
        .isEqualTo(400);
  }

  @Test
  void le_client_annule_avant_le_demarrage_et_la_demande_est_annulee() throws Exception {
    HttpResponse<String> annulation = missions.agir(CLIENT, client, missionId, "annulation");

    assertThat(annulation.statusCode()).isEqualTo(200);
    verifierSansFuite(annulation);
    verifierQuePlusRienNeChange("ANNULEE", "ANNULEE");
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT statut FROM offre WHERE demande_id = ?", String.class, demandeId))
        .isEqualTo("ACCEPTEE");
  }

  @Test
  void l_artisan_annule_une_mission_en_cours() throws Exception {
    missions.planifier(artisan, missionId, dans(2));
    missions.agir(ARTISAN, artisan, missionId, "demarrage");

    HttpResponse<String> annulation = missions.agir(ARTISAN, artisan, missionId, "annulation");

    assertThat(annulation.statusCode()).isEqualTo(200);
    verifierSansFuite(annulation);
    assertThat(statutMission()).isEqualTo("ANNULEE");
    assertThat(statutDemande()).isEqualTo("ANNULEE");
  }

  /**
   * La verification peut etre perdue en route (changement de SIRET) : l'artisan finit quand meme.
   */
  @Test
  void un_artisan_qui_n_est_plus_verifie_peut_finir_sa_mission() throws Exception {
    jdbcTemplate.update(
        "UPDATE profil_artisan SET statut_verification = 'EN_ATTENTE' WHERE id ="
            + " (SELECT artisan_id FROM offre WHERE demande_id = ?)",
        demandeId);

    assertThat(missions.planifier(artisan, missionId, dans(2)).statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "demarrage").statusCode()).isEqualTo(200);
    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(200);
  }

  /** Si la demande ne peut pas suivre, la mission garde son etat : une seule transaction. */
  @Test
  void terminer_est_annule_en_entier_si_la_demande_ne_peut_pas_etre_terminee() throws Exception {
    missions.planifier(artisan, missionId, dans(2));
    missions.agir(ARTISAN, artisan, missionId, "demarrage");
    jdbcTemplate.update("UPDATE demande SET statut = 'ANNULEE' WHERE id = ?", demandeId);

    assertThat(missions.agir(ARTISAN, artisan, missionId, "fin").statusCode()).isEqualTo(400);
    assertThat(statutMission()).isEqualTo("EN_COURS");
  }

  @Test
  void la_mission_d_autrui_repond_404() throws Exception {
    String autreArtisan = comptes.creerArtisan(email("autre"), comptes.specialite(0), true);
    String autreClient = comptes.inscrireEtConnecter(email("intrus"), "CLIENT");

    HttpResponse<String> planification = missions.planifier(autreArtisan, missionId, dans(2));
    assertThat(planification.statusCode()).isEqualTo(404);
    assertThat(planification.body()).contains("Mission introuvable");
    for (String action : ACTIONS) {
      assertThat(missions.agir(ARTISAN, autreArtisan, missionId, action).statusCode())
          .isEqualTo(404);
      assertThat(missions.agir(ARTISAN, artisan, 999_999L, action).statusCode()).isEqualTo(404);
    }
    assertThat(missions.agir(CLIENT, autreClient, missionId, "annulation").statusCode())
        .isEqualTo(404);
    assertThat(statutMission()).isEqualTo("PLANIFIEE");
  }

  @Test
  void un_mauvais_role_recoit_403_et_sans_jeton_401() throws Exception {
    String admin = comptes.connecterAdministrateur(email("admin"));
    for (String jeton : List.of(client, admin)) {
      assertThat(missions.planifier(jeton, missionId, dans(2)).statusCode()).isEqualTo(403);
      for (String action : ACTIONS) {
        assertThat(missions.agir(ARTISAN, jeton, missionId, action).statusCode()).isEqualTo(403);
      }
    }
    for (String jeton : List.of(artisan, admin)) {
      assertThat(missions.agir(CLIENT, jeton, missionId, "annulation").statusCode()).isEqualTo(403);
    }
    assertThat(missions.planifier(null, missionId, dans(2)).statusCode()).isEqualTo(401);
    for (String action : ACTIONS) {
      assertThat(missions.agir(ARTISAN, null, missionId, action).statusCode()).isEqualTo(401);
    }
    assertThat(missions.agir(CLIENT, null, missionId, "annulation").statusCode()).isEqualTo(401);
  }

  private void verifierQuePlusRienNeChange(String mission, String demande) throws Exception {
    assertThat(missions.planifier(artisan, missionId, dans(2)).statusCode()).isEqualTo(400);
    for (String action : ACTIONS) {
      assertThat(missions.agir(ARTISAN, artisan, missionId, action).statusCode()).isEqualTo(400);
    }
    assertThat(missions.agir(CLIENT, client, missionId, "annulation").statusCode()).isEqualTo(400);
    assertThat(statutMission()).isEqualTo(mission);
    assertThat(statutDemande()).isEqualTo(demande);
  }

  private static void verifierSansFuite(HttpResponse<String> reponse) {
    assertThat(reponse.body())
        .doesNotContain("rue Cachee", "Clientissime", "Lea", "0600000001")
        .doesNotContain("Legalissime", "Hortense", "0600000002", "@exemple.fr")
        .doesNotContainIgnoringCase("siret")
        .doesNotContainPattern("\\d{14}");
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }

  private String statutMission() {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM mission WHERE id = ?", String.class, missionId);
  }

  private String statutDemande() {
    return jdbcTemplate.queryForObject(
        "SELECT statut FROM demande WHERE id = ?", String.class, demandeId);
  }
}
