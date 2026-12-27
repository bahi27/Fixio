package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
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

/** Administration des comptes : la suspension coupe toutes les sessions et la connexion. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminUtilisateurIntegrationTest {

  private static final String UTILISATEURS = "/api/admin/utilisateurs";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void la_suspension_revoque_les_sessions_puis_la_reactivation_rouvre_la_connexion()
      throws Exception {
    String admin = comptes.connecterAdministrateur("admin.comptes@exemple.fr");
    String session1 = comptes.inscrireEtConnecter("suspendu@exemple.fr", "CLIENT");
    String session2 = comptes.connecter("suspendu@exemple.fr");
    Long id = utilisateurRepository.trouverParEmail("suspendu@exemple.fr").orElseThrow().getId();

    HttpResponse<String> suspension =
        requetes.envoyer(
            "POST", UTILISATEURS + "/" + id + "/suspension", "{\"motif\":\"Abus\"}", admin);

    assertThat(suspension.statusCode()).isEqualTo(200);
    assertThat(suspension.body()).contains("\"statut\":\"SUSPENDU\"", "suspendu@exemple.fr");
    assertThat(statut("GET", "/api/utilisateurs/moi", session1)).isEqualTo(401);
    assertThat(statut("GET", "/api/utilisateurs/moi", session2)).isEqualTo(401);
    assertThat(connexion("suspendu@exemple.fr")).isEqualTo(400);
    assertThat(statut("POST", UTILISATEURS + "/" + id + "/reactivation", admin)).isEqualTo(200);
    assertThat(connexion("suspendu@exemple.fr")).isEqualTo(200);
    assertThat(requetes.envoyer("GET", "/api/admin/audit?cibleId=" + id, null, admin).body())
        .contains("UTILISATEUR_SUSPENDU", "UTILISATEUR_REACTIVE", "\"detail\":\"motif fourni\"");
  }

  @Test
  void la_liste_montre_l_email_mais_ni_le_nom_ni_le_telephone() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.liste@exemple.fr");
    comptes.inscrireEtConnecter(
        "liste.client@exemple.fr", "CLIENT", "Zebulon", "Ysolde", "0699887766");

    HttpResponse<String> liste =
        requetes.envoyer(
            "GET", UTILISATEURS + "?role=CLIENT&email=Liste.Client@exemple.fr", null, admin);

    assertThat(liste.statusCode()).isEqualTo(200);
    assertThat(liste.body())
        .contains("\"total\":1", "liste.client@exemple.fr", "\"taille\":20")
        .doesNotContain("Zebulon", "Ysolde", "0699887766", "motDePasse", "$2");
  }

  @Test
  void le_detail_montre_les_coordonnees_jamais_le_mot_de_passe_et_se_journalise() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.detail@exemple.fr");
    String client =
        comptes.inscrireEtConnecter(
            "detail.client@exemple.fr", "CLIENT", "Zebulon", "Ysolde", "0699887766");
    Long id =
        utilisateurRepository.trouverParEmail("detail.client@exemple.fr").orElseThrow().getId();
    String chemin = UTILISATEURS + "/" + id;

    HttpResponse<String> detail = requetes.envoyer("GET", chemin, null, admin);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body())
        .contains("\"id\":" + id, "detail.client@exemple.fr", "Zebulon", "Ysolde", "0699887766")
        .doesNotContain("motDePasse", "$2");
    assertThat(requetes.envoyer("GET", "/api/admin/audit?cibleId=" + id, null, admin).body())
        .contains("COMPTE_CONSULTE");
    assertThat(statut("GET", UTILISATEURS + "/999999", admin)).isEqualTo(404);
    assertThat(statut("GET", chemin, client)).isEqualTo(403);
    assertThat(statut("GET", chemin, null)).isEqualTo(401);
  }

  @Test
  void erreurs_et_acces_refuse_aux_autres_roles() throws Exception {
    String admin = comptes.connecterAdministrateur("admin.erreurs@exemple.fr");
    String autreAdmin = comptes.connecterAdministrateur("admin.autre@exemple.fr");
    String client = comptes.inscrireEtConnecter("client.erreurs@exemple.fr", "CLIENT");
    String artisan = comptes.inscrireEtConnecter("artisan.erreurs@exemple.fr", "ARTISAN");
    Long adminId =
        utilisateurRepository.trouverParEmail("admin.autre@exemple.fr").orElseThrow().getId();

    assertThat(statut("GET", UTILISATEURS, null)).isEqualTo(401);
    assertThat(statut("GET", UTILISATEURS, client)).isEqualTo(403);
    assertThat(statut("GET", UTILISATEURS, artisan)).isEqualTo(403);
    assertThat(statut("GET", UTILISATEURS + "?taille=51", admin)).isEqualTo(400);
    assertThat(statut("GET", UTILISATEURS + "?statut=INCONNU", admin)).isEqualTo(400);
    assertThat(statut("POST", UTILISATEURS + "/999999/suspension", admin)).isEqualTo(404);
    assertThat(statut("POST", UTILISATEURS + "/" + adminId + "/suspension", admin)).isEqualTo(400);
    assertThat(statut("GET", UTILISATEURS, autreAdmin)).isEqualTo(200);
    String motifTropLong = "{\"motif\":\"" + "x".repeat(501) + "\"}";
    assertThat(
            requetes
                .envoyer("POST", UTILISATEURS + "/" + adminId + "/suspension", motifTropLong, admin)
                .statusCode())
        .isEqualTo(400);
  }

  private int statut(String methode, String chemin, String jeton) throws Exception {
    return requetes.envoyer(methode, chemin, null, jeton).statusCode();
  }

  private int connexion(String email) throws Exception {
    String corps =
        "{\"email\":\"%s\",\"motDePasse\":\"%s\"}".formatted(email, ComptesDeTest.MOT_DE_PASSE);
    return requetes.envoyer("POST", "/api/auth/connexion", corps, null).statusCode();
  }
}
