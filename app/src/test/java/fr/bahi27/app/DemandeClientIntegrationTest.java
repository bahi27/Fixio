package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

/** Demandes du client par HTTP, sans profil (configuration de production). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DemandeClientIntegrationTest {

  private static final String DEMANDES = "/api/clients/moi/demandes";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;
  private Long specialiteId;

  @BeforeEach
  void preparer() throws Exception {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    specialiteId = comptes.specialite(0);
  }

  @Test
  void parcours_complet_creer_modifier_publier_annuler() throws Exception {
    String jeton = comptes.inscrireEtConnecter("parcours@exemple.fr", "CLIENT");
    Long adresseId = comptes.ajouterAdresse(jeton, "3 rue du Port", "69001", "Lyon");

    HttpResponse<String> creation =
        requetes.envoyer("POST", DEMANDES, corps("Fuite", adresseId, 10_000, 20_000), jeton);
    assertThat(creation.statusCode()).isEqualTo(201);
    assertThat(creation.body())
        .contains("\"statut\":\"BROUILLON\"", "\"ville\":\"Lyon\"", "\"codePostal\":\"69001\"");
    Long id = ComptesDeTest.premierId(creation.body());
    String demande = DEMANDES + "/" + id;

    assertThat(requetes.envoyer("GET", demande, null, jeton).body())
        .contains("\"titre\":\"Fuite\"");
    HttpResponse<String> modification =
        requetes.envoyer("PUT", demande, corps("Fuite urgente", adresseId, 5_000, 9_000), jeton);
    assertThat(modification.statusCode()).isEqualTo(200);
    assertThat(modification.body()).contains("\"titre\":\"Fuite urgente\"");

    HttpResponse<String> publication =
        requetes.envoyer("POST", demande + "/publication", null, jeton);
    assertThat(publication.statusCode()).isEqualTo(200);
    assertThat(publication.body()).contains("\"statut\":\"PUBLIEE\"");
    assertThat(
            requetes
                .envoyer("PUT", demande, corps("Trop tard", adresseId, 1, 2), jeton)
                .statusCode())
        .isEqualTo(400);

    HttpResponse<String> annulation =
        requetes.envoyer("POST", demande + "/annulation", null, jeton);
    assertThat(annulation.statusCode()).isEqualTo(200);
    assertThat(annulation.body()).contains("\"statut\":\"ANNULEE\"");
    assertThat(requetes.envoyer("POST", demande + "/annulation", null, jeton).statusCode())
        .isEqualTo(400);
  }

  @Test
  void la_liste_est_paginee_et_ne_contient_que_ses_demandes() throws Exception {
    String jeton = comptes.inscrireEtConnecter("liste@exemple.fr", "CLIENT");
    Long adresseId = comptes.ajouterAdresse(jeton, "1 rue A", "75001", "Paris");
    String autre = comptes.inscrireEtConnecter("liste.autre@exemple.fr", "CLIENT");
    Long adresseAutre = comptes.ajouterAdresse(autre, "2 rue B", "75002", "Paris");
    requetes.envoyer("POST", DEMANDES, corps("Premiere", adresseId, 1, 2), jeton);
    requetes.envoyer("POST", DEMANDES, corps("Seconde", adresseId, 1, 2), jeton);
    requetes.envoyer("POST", DEMANDES, corps("Celle d'un autre", adresseAutre, 1, 2), autre);

    HttpResponse<String> page = requetes.envoyer("GET", DEMANDES + "?page=0&taille=1", null, jeton);

    assertThat(page.statusCode()).isEqualTo(200);
    assertThat(page.body())
        .contains("\"total\":2", "\"taille\":1", "\"titre\":\"Seconde\"")
        .doesNotContain("Celle d'un autre", "Premiere");
    assertThat(requetes.envoyer("GET", DEMANDES, null, jeton).body()).contains("\"taille\":20");
    assertThat(requetes.envoyer("GET", DEMANDES + "?taille=51", null, jeton).statusCode())
        .isEqualTo(400);
  }

  @Test
  void le_client_filtre_ses_demandes_par_statut_sans_voir_celles_des_autres() throws Exception {
    String jeton = comptes.inscrireEtConnecter("filtre@exemple.fr", "CLIENT");
    Long adresseId = comptes.ajouterAdresse(jeton, "1 rue A", "75001", "Paris");
    String autre = comptes.inscrireEtConnecter("filtre.autre@exemple.fr", "CLIENT");
    requetes.envoyer("POST", DEMANDES, corps("Brouillon", adresseId, 1, 2), jeton);

    assertThat(requetes.envoyer("GET", DEMANDES + "?statut=BROUILLON", null, jeton).body())
        .contains("\"total\":1");
    assertThat(requetes.envoyer("GET", DEMANDES + "?statut=PUBLIEE", null, jeton).body())
        .contains("\"total\":0");
    assertThat(requetes.envoyer("GET", DEMANDES + "?statut=BROUILLON", null, autre).body())
        .contains("\"total\":0");
    assertThat(requetes.envoyer("GET", DEMANDES + "?statut=PERDUE", null, jeton).statusCode())
        .isEqualTo(400);
  }

  @Test
  void les_donnees_invalides_sont_refusees_avec_400() throws Exception {
    String jeton = comptes.inscrireEtConnecter("invalide@exemple.fr", "CLIENT");
    Long adresseId = comptes.ajouterAdresse(jeton, "1 rue A", "75001", "Paris");

    assertThat(envoyerCreation(jeton, corps("", adresseId, 1, 2))).isEqualTo(400);
    assertThat(envoyerCreation(jeton, corps("Budget", adresseId, 30_000, 10_000))).isEqualTo(400);
    assertThat(envoyerCreation(jeton, corps("Budget", adresseId, 0, 10_000))).isEqualTo(400);
    assertThat(envoyerCreation(jeton, corps("x".repeat(121), adresseId, 1, 2))).isEqualTo(400);
    String datePassee =
        corps("Passee", adresseId, 1, 2)
            .replaceAll(
                "\"dateInterventionSouhaitee\":\"[^\"]+\"",
                "\"dateInterventionSouhaitee\":\"2020-01-01T00:00:00Z\"");
    assertThat(envoyerCreation(jeton, datePassee)).isEqualTo(400);
    String specialiteInconnue =
        corps("Inconnue", adresseId, 1, 2)
            .replace("\"specialiteId\":" + specialiteId, "\"specialiteId\":999999");
    assertThat(envoyerCreation(jeton, specialiteInconnue)).isEqualTo(400);
    assertThat(envoyerCreation(jeton, "{\"titre\":\"Sans le reste\"}")).isEqualTo(400);
  }

  @Test
  void l_adresse_d_un_autre_client_repond_404() throws Exception {
    String jeton = comptes.inscrireEtConnecter("adresse.intrus@exemple.fr", "CLIENT");
    String victime = comptes.inscrireEtConnecter("adresse.victime@exemple.fr", "CLIENT");
    Long adresseVictime = comptes.ajouterAdresse(victime, "9 rue Secrete", "13001", "Marseille");

    HttpResponse<String> reponse =
        requetes.envoyer("POST", DEMANDES, corps("Intrus", adresseVictime, 1, 2), jeton);

    assertThat(reponse.statusCode()).isEqualTo(404);
    assertThat(reponse.body()).doesNotContain("Secrete", "Marseille");
  }

  @Test
  void la_demande_d_un_autre_client_repond_404_sur_chaque_route() throws Exception {
    String victime = comptes.inscrireEtConnecter("demande.victime@exemple.fr", "CLIENT");
    Long adresseVictime = comptes.ajouterAdresse(victime, "1 rue A", "75001", "Paris");
    Long id =
        ComptesDeTest.premierId(
            requetes
                .envoyer("POST", DEMANDES, corps("Titre prive", adresseVictime, 1, 2), victime)
                .body());
    String intrus = comptes.inscrireEtConnecter("demande.intrus@exemple.fr", "CLIENT");
    Long adresseIntrus = comptes.ajouterAdresse(intrus, "2 rue B", "75002", "Paris");
    String demande = DEMANDES + "/" + id;

    for (HttpResponse<String> reponse :
        List.of(
            requetes.envoyer("GET", demande, null, intrus),
            requetes.envoyer("PUT", demande, corps("Pirate", adresseIntrus, 1, 2), intrus),
            requetes.envoyer("POST", demande + "/publication", null, intrus),
            requetes.envoyer("POST", demande + "/annulation", null, intrus),
            requetes.envoyer("GET", DEMANDES + "/999999", null, intrus))) {
      assertThat(reponse.statusCode()).isEqualTo(404);
      assertThat(reponse.body()).doesNotContain("Titre prive");
    }
    assertThat(requetes.envoyer("GET", demande, null, victime).body()).contains("BROUILLON");
  }

  @Test
  void un_artisan_ou_un_administrateur_recoit_403_sur_chaque_route() throws Exception {
    String artisan = comptes.inscrireEtConnecter("demande.artisan@exemple.fr", "ARTISAN");
    String admin = comptes.connecterAdministrateur("demande.admin@exemple.fr");

    for (String jeton : List.of(artisan, admin)) {
      assertThat(statutsDesRoutes(jeton)).containsOnly(403);
    }
  }

  @Test
  void sans_jeton_chaque_route_repond_401() throws Exception {
    assertThat(statutsDesRoutes(null)).containsOnly(401);
  }

  private List<Integer> statutsDesRoutes(String jeton) throws Exception {
    String corps = corps("Titre", 1L, 1, 2);
    return List.of(
        requetes.envoyer("POST", DEMANDES, corps, jeton).statusCode(),
        requetes.envoyer("GET", DEMANDES, null, jeton).statusCode(),
        requetes.envoyer("GET", DEMANDES + "/1", null, jeton).statusCode(),
        requetes.envoyer("PUT", DEMANDES + "/1", corps, jeton).statusCode(),
        requetes.envoyer("POST", DEMANDES + "/1/publication", null, jeton).statusCode(),
        requetes.envoyer("POST", DEMANDES + "/1/annulation", null, jeton).statusCode());
  }

  private int envoyerCreation(String jeton, String corps) throws Exception {
    return requetes.envoyer("POST", DEMANDES, corps, jeton).statusCode();
  }

  private String corps(String titre, Long adresseId, long budgetMin, long budgetMax) {
    return """
        {"specialiteId":%d,"adresseId":%d,"titre":"%s","description":"L'eau coule",
         "budgetMinCentimes":%d,"budgetMaxCentimes":%d,"urgence":"NORMALE",
         "dateInterventionSouhaitee":"%s"}
        """
        .formatted(
            specialiteId,
            adresseId,
            titre,
            budgetMin,
            budgetMax,
            Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS));
  }
}
