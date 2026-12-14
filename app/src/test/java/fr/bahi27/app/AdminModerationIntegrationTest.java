package fr.bahi27.app;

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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Moderation par HTTP, sans profil : masquage d'une demande et annulation d'une mission. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminModerationIntegrationTest {

  private static final String ADMIN_DEMANDES = "/api/admin/demandes/";
  private static final String VUE_ARTISAN = "/api/artisans/moi/demandes";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private String admin;
  private String client;
  private String artisan;
  private Long demandeId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    Long specialiteId = comptes.specialite(0);
    admin = comptes.connecterAdministrateur(email("admin"));
    client =
        comptes.inscrireEtConnecter(email("client"), "CLIENT", "Clientissime", "Lea", "0600000001");
    artisan =
        comptes.creerArtisan(
            email("artisan"), specialiteId, true, "Legalissime", "Hortense", "0600000002");
    demandeId =
        new DemandesDeTest(requetes, comptes)
            .creerEtPublier(client, specialiteId, "Fuite", "12 rue Cachee");
  }

  @Test
  void une_demande_masquee_disparait_pour_l_artisan_et_reste_visible_du_client() throws Exception {
    assertThat(statut("GET", VUE_ARTISAN + "/" + demandeId, null, artisan)).isEqualTo(200);

    HttpResponse<String> masquage =
        requetes.envoyer(
            "POST", ADMIN_DEMANDES + demandeId + "/masquage", "{\"motif\":\"Spam\"}", admin);

    assertThat(masquage.statusCode()).isEqualTo(200);
    assertThat(masquage.body()).contains("\"masquee\":true");
    assertThat(statut("GET", VUE_ARTISAN + "/" + demandeId, null, artisan)).isEqualTo(404);
    assertThat(requetes.envoyer("GET", VUE_ARTISAN, null, artisan).body()).contains("\"total\":0");
    assertThat(statut("POST", VUE_ARTISAN + "/" + demandeId + "/offres", offre(), artisan))
        .isEqualTo(404);
    assertThat(
            requetes.envoyer("GET", DemandesDeTest.DEMANDES + "/" + demandeId, null, client).body())
        .contains("\"masquee\":true");
    assertThat(statut("POST", ADMIN_DEMANDES + demandeId + "/demasquage", null, admin))
        .isEqualTo(200);
    assertThat(statut("GET", VUE_ARTISAN + "/" + demandeId, null, artisan)).isEqualTo(200);
    assertThat(journal("DEMANDE_MASQUEE"))
        .contains("\"detail\":\"motif fourni\"")
        .doesNotContain("Spam");
  }

  @Test
  void une_offre_ne_s_accepte_pas_sur_une_demande_masquee() throws Exception {
    HttpResponse<String> offre =
        requetes.envoyer("POST", VUE_ARTISAN + "/" + demandeId + "/offres", offre(), artisan);
    Long offreId = ComptesDeTest.premierId(offre.body());
    statut("POST", ADMIN_DEMANDES + demandeId + "/masquage", null, admin);

    String acceptation =
        DemandesDeTest.DEMANDES + "/" + demandeId + "/offres/" + offreId + "/acceptation";

    assertThat(statut("POST", acceptation, null, client)).isEqualTo(400);
    assertThat(
            requetes.envoyer("GET", "/api/admin/offres?demandeId=" + demandeId, null, admin).body())
        .contains("\"total\":1", "\"statut\":\"EN_ATTENTE\"");
  }

  @Test
  void l_administrateur_annule_une_mission_et_les_deux_participants_lisent_le_motif()
      throws Exception {
    Long missionId = new MissionsDeTest(requetes).creer(client, artisan, demandeId);
    String annulation = "/api/admin/missions/" + missionId + "/annulation";

    assertThat(statut("POST", annulation, "{\"motif\":\"abc\"}", admin)).isEqualTo(400);
    assertThat(statut("POST", annulation, "{}", admin)).isEqualTo(400);
    HttpResponse<String> annulee =
        requetes.envoyer("POST", annulation, "{\"motif\":\"Litige ouvert\"}", admin);

    assertThat(annulee.statusCode()).isEqualTo(200);
    assertThat(annulee.body()).contains("\"statut\":\"ANNULEE\"");
    for (String vue : new String[] {MissionsDeTest.CLIENT, MissionsDeTest.ARTISAN}) {
      String jeton = vue.equals(MissionsDeTest.CLIENT) ? client : artisan;
      assertThat(requetes.envoyer("GET", vue + "/" + missionId, null, jeton).body())
          .contains("\"motifAnnulation\":\"Litige ouvert\"");
    }
    assertThat(requetes.envoyer("GET", "/api/admin/demandes?statut=ANNULEE", null, admin).body())
        .contains("\"id\":" + demandeId);
    assertThat(statut("POST", annulation, "{\"motif\":\"Encore une fois\"}", admin)).isEqualTo(400);
    assertThat(journal("MISSION_ANNULEE"))
        .contains("\"detail\":\"motif fourni\"")
        .doesNotContain("Litige ouvert");
  }

  @Test
  void les_listes_sont_bornees_sans_fuite_et_reservees_a_l_administrateur() throws Exception {
    new MissionsDeTest(requetes).creer(client, artisan, demandeId);
    for (String liste : new String[] {"demandes", "offres", "missions"}) {
      String chemin = "/api/admin/" + liste;
      HttpResponse<String> page = requetes.envoyer("GET", chemin, null, admin);
      assertThat(page.statusCode()).isEqualTo(200);
      assertThat(page.body())
          .contains("\"elements\":[{", "\"taille\":20")
          .doesNotContain(
              "rue Cachee", "Clientissime", "Lea", "Hortense", "Legalissime", "0600000", "@");
      assertThat(statut("GET", chemin + "?taille=51", null, admin)).isEqualTo(400);
      assertThat(statut("GET", chemin + "?statut=INCONNU", null, admin)).isEqualTo(400);
      assertThat(statut("GET", chemin, null, null)).isEqualTo(401);
      assertThat(statut("GET", chemin, null, client)).isEqualTo(403);
      assertThat(statut("GET", chemin, null, artisan)).isEqualTo(403);
    }
    assertThat(statut("POST", ADMIN_DEMANDES + "999999/masquage", null, admin)).isEqualTo(404);
    assertThat(
            statut(
                "POST", "/api/admin/missions/999999/annulation", "{\"motif\":\"Motif ok\"}", admin))
        .isEqualTo(404);
  }

  private String journal(String action) throws Exception {
    return requetes.envoyer("GET", "/api/admin/audit?action=" + action, null, admin).body();
  }

  private int statut(String methode, String chemin, String corps, String jeton) throws Exception {
    return requetes.envoyer(methode, chemin, corps, jeton).statusCode();
  }

  private static String offre() {
    return """
        {"prixProposeCentimes":30000,"description":"Joint","dureeEstimeeHeures":1.0,
         "dateExpiration":"%s"}
        """
        .formatted(MissionsDeTest.dans(5));
  }

  private static String email(String prefixe) {
    return prefixe + System.nanoTime() + "@exemple.fr";
  }
}
