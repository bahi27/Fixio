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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Liste et detail des missions : qui voit quoi, selon le role et le statut, sur le corps brut. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class MissionConsultationIntegrationTest {

  private static final String RUE = "12 rue Cachee";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private DemandesDeTest demandes;
  private MissionsDeTest missions;
  private Long specialiteId;
  private String client;
  private String artisan;
  private Long demandeId;
  private Long missionId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    demandes = new DemandesDeTest(requetes, comptes);
    missions = new MissionsDeTest(requetes);
    specialiteId = comptes.specialite(0);
    client =
        comptes.inscrireEtConnecter(
            email("secret.client"), "CLIENT", "Clientissime", "Leopoldine", "0600000001");
    artisan =
        comptes.creerArtisan(
            email("secret.artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000002");
    demandeId = demandes.creerEtPublier(client, specialiteId, "Fuite", RUE);
    missionId = missions.creer(client, artisan, demandeId);
  }

  @Test
  void le_client_voit_le_nom_public_et_le_telephone_de_l_artisan() throws Exception {
    HttpResponse<String> detail = obtenir(CLIENT + "/" + missionId, client);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body())
        .contains("\"artisanNomAffichage\":\"Artisan Test\"", "0600000002", RUE, "Fuite")
        .doesNotContain("Legalissime", "Hortense", "@exemple.fr")
        .doesNotContainIgnoringCase("siret")
        .doesNotContainPattern("\\d{14}");
  }

  @Test
  void l_artisan_voit_l_adresse_le_prenom_et_le_telephone_du_client() throws Exception {
    HttpResponse<String> detail = obtenir(ARTISAN + "/" + missionId, artisan);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body())
        .contains("\"clientPrenom\":\"Leopoldine\"", "0600000001", RUE, "13008")
        .doesNotContain("Clientissime", "@exemple.fr");
  }

  /** La rue ne sort que par le detail de la mission, jamais par les autres routes de l'artisan. */
  @Test
  void l_artisan_retenu_ne_voit_la_rue_nulle_part_ailleurs() throws Exception {
    for (String chemin :
        List.of(
            ARTISAN,
            "/api/artisans/moi/demandes",
            "/api/artisans/moi/demandes/" + demandeId,
            "/api/artisans/moi/offres")) {
      HttpResponse<String> reponse = obtenir(chemin, artisan);
      assertThat(reponse.statusCode()).as(chemin).isEqualTo(200);
      assertThat(reponse.body())
          .as(chemin)
          .doesNotContain(RUE, "Clientissime", "Leopoldine", "0600000001", "@exemple.fr");
    }
  }

  @Test
  void les_coordonnees_restent_en_cours_et_disparaissent_a_la_fin() throws Exception {
    missions.planifier(artisan, missionId, dans(2));
    missions.agir(ARTISAN, artisan, missionId, "demarrage");
    assertThat(obtenir(ARTISAN + "/" + missionId, artisan).body()).contains(RUE, "0600000001");
    assertThat(obtenir(CLIENT + "/" + missionId, client).body()).contains(RUE, "0600000002");

    missions.agir(ARTISAN, artisan, missionId, "fin");

    verifierSansCoordonnees("TERMINEE");
  }

  @Test
  void les_coordonnees_disparaissent_apres_une_annulation() throws Exception {
    missions.agir(CLIENT, client, missionId, "annulation");

    verifierSansCoordonnees("ANNULEE");
  }

  @Test
  void chacun_filtre_ses_missions_par_statut_et_un_statut_inconnu_est_refuse() throws Exception {
    for (String[] cote : new String[][] {{CLIENT, client}, {ARTISAN, artisan}}) {
      assertThat(obtenir(cote[0] + "?statut=PLANIFIEE", cote[1]).body())
          .contains("\"total\":1", "\"id\":" + missionId);
      assertThat(obtenir(cote[0] + "?statut=TERMINEE", cote[1]).body()).contains("\"total\":0");
      assertThat(obtenir(cote[0] + "?statut=PERDUE", cote[1]).statusCode()).isEqualTo(400);
    }
  }

  @Test
  void chacun_liste_ses_missions_paginees_sans_coordonnees() throws Exception {
    Long seconde =
        missions.creer(
            client, artisan, demandes.creerEtPublier(client, specialiteId, "Autre", RUE));

    for (String[] cas : new String[][] {{CLIENT, client}, {ARTISAN, artisan}}) {
      HttpResponse<String> page = obtenir(cas[0] + "?page=0&taille=1", cas[1]);
      assertThat(page.body()).contains("\"total\":2", "\"id\":" + seconde + ",");
      assertThat(obtenir(cas[0] + "?page=1&taille=1", cas[1]).body())
          .contains("\"id\":" + missionId + ",");
      assertThat(page.body())
          .doesNotContain(RUE, "Clientissime", "Leopoldine", "0600000001", "0600000002")
          .doesNotContain("Legalissime", "Hortense", "@exemple.fr")
          .doesNotContainIgnoringCase("siret");
      assertThat(obtenir(cas[0], cas[1]).body()).contains("\"taille\":20");
      assertThat(obtenir(cas[0] + "?taille=50", cas[1]).statusCode()).isEqualTo(200);
      assertThat(obtenir(cas[0] + "?taille=51", cas[1]).statusCode()).isEqualTo(400);
    }
  }

  @Test
  void la_mission_d_autrui_est_introuvable_et_absente_des_listes() throws Exception {
    String autreClient = comptes.inscrireEtConnecter(email("intrus"), "CLIENT");
    String autreArtisan = comptes.creerArtisan(email("autre"), specialiteId, true);

    for (String[] cas : new String[][] {{CLIENT, autreClient}, {ARTISAN, autreArtisan}}) {
      HttpResponse<String> autrui = obtenir(cas[0] + "/" + missionId, cas[1]);
      HttpResponse<String> absente = obtenir(cas[0] + "/999999", cas[1]);
      assertThat(autrui.statusCode()).isEqualTo(404);
      assertThat(absente.statusCode()).isEqualTo(404);
      assertThat(autrui.body()).contains("Mission introuvable").doesNotContain(RUE);
      assertThat(obtenir(cas[0], cas[1]).body()).contains("\"total\":0");
    }
  }

  @Test
  void un_mauvais_role_recoit_403_et_sans_jeton_401() throws Exception {
    String admin = comptes.connecterAdministrateur(email("admin"));
    for (String suffixe : List.of("", "/" + missionId)) {
      assertThat(obtenir(CLIENT + suffixe, artisan).statusCode()).isEqualTo(403);
      assertThat(obtenir(CLIENT + suffixe, admin).statusCode()).isEqualTo(403);
      assertThat(obtenir(CLIENT + suffixe, null).statusCode()).isEqualTo(401);
      assertThat(obtenir(ARTISAN + suffixe, client).statusCode()).isEqualTo(403);
      assertThat(obtenir(ARTISAN + suffixe, admin).statusCode()).isEqualTo(403);
      assertThat(obtenir(ARTISAN + suffixe, null).statusCode()).isEqualTo(401);
    }
  }

  private void verifierSansCoordonnees(String statut) throws Exception {
    HttpResponse<String> vueClient = obtenir(CLIENT + "/" + missionId, client);
    HttpResponse<String> vueArtisan = obtenir(ARTISAN + "/" + missionId, artisan);
    for (HttpResponse<String> vue : List.of(vueClient, vueArtisan)) {
      assertThat(vue.statusCode()).isEqualTo(200);
      assertThat(vue.body())
          .contains("\"statut\":\"" + statut + "\"", "\"ville\":\"Marseille\"")
          .doesNotContain(RUE, "13008", "0600000001", "0600000002", "Leopoldine", "Hortense");
    }
    assertThat(vueClient.body()).contains("Artisan Test");
  }

  private HttpResponse<String> obtenir(String chemin, String jeton) throws Exception {
    return requetes.envoyer("GET", chemin, null, jeton);
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
