package fr.bahi27.app;

import static fr.bahi27.app.support.FauxCourrielConfiguration.dernierJetonPour;
import static fr.bahi27.app.support.FauxCourrielConfiguration.dernierPour;
import static fr.bahi27.app.support.FauxCourrielConfiguration.pour;
import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.Visiteurs;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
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

/** Confirmation d'adresse et mot de passe oublie, lancement reel sans profil (production). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CourrielCompteIntegrationTest {

  private static final String NOUVEAU = "nouveau-mot-de-passe-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JdbcTemplate jdbcTemplate;

  private RequetesHttp requetes;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
    comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
  }

  @Test
  void l_inscription_envoie_un_lien_qui_confirme_l_adresse_une_seule_fois() throws Exception {
    String jeton = comptes.inscrireEtConnecter("conf.marie@exemple.fr", "CLIENT");
    assertThat(dernierPour("conf.marie@exemple.fr").orElseThrow().corps())
        .contains("https://fixio.test/confirmation-email#jeton=");
    assertThat(profil(jeton)).contains("\"emailConfirme\":false");
    String lien = dernierJetonPour("conf.marie@exemple.fr");

    assertThat(poster("/api/auth/confirmation-email", corpsJeton(lien)).statusCode())
        .isEqualTo(204);

    assertThat(profil(jeton)).contains("\"emailConfirme\":true");
    HttpResponse<String> rejeu = poster("/api/auth/confirmation-email", corpsJeton(lien));
    assertThat(rejeu.statusCode()).isEqualTo(400);
    assertThat(rejeu.body()).contains("Ce lien n'est plus valable");
    assertThat(empreintes()).doesNotContain(lien);
  }

  @Test
  void le_renvoi_exige_d_etre_connecte_et_invalide_l_ancien_lien() throws Exception {
    String jeton = comptes.inscrireEtConnecter("conf.paul@exemple.fr", "CLIENT");
    String ancien = dernierJetonPour("conf.paul@exemple.fr");
    String renvoi = "/api/utilisateurs/moi/confirmation-email";

    assertThat(requetes.envoyer("POST", renvoi, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("POST", renvoi, null, jeton).statusCode()).isEqualTo(202);

    assertThat(pour("conf.paul@exemple.fr")).hasSize(2);
    assertThat(poster("/api/auth/confirmation-email", corpsJeton(ancien)).statusCode())
        .isEqualTo(400);
    String nouveau = dernierJetonPour("conf.paul@exemple.fr");
    assertThat(poster("/api/auth/confirmation-email", corpsJeton(nouveau)).statusCode())
        .isEqualTo(204);
  }

  @Test
  void mot_de_passe_oublie_repond_pareil_que_l_adresse_existe_ou_non() throws Exception {
    comptes.inscrireEtConnecter("oubli.lea@exemple.fr", "CLIENT");

    HttpResponse<String> connue =
        poster("/api/auth/mot-de-passe-oublie", corpsEmail("oubli.lea@exemple.fr"));
    HttpResponse<String> inconnue =
        poster("/api/auth/mot-de-passe-oublie", corpsEmail("personne@exemple.fr"));

    assertThat(connue.statusCode()).isEqualTo(202).isEqualTo(inconnue.statusCode());
    assertThat(connue.body()).isEqualTo(inconnue.body()).isEmpty();
    assertThat(pour("personne@exemple.fr")).isEmpty();
    assertThat(dernierPour("oubli.lea@exemple.fr").orElseThrow().corps())
        .contains("https://fixio.test/reinitialisation#jeton=");
  }

  @Test
  void reinitialiser_change_le_mot_de_passe_et_deconnecte_partout() throws Exception {
    String session = comptes.inscrireEtConnecter("oubli.max@exemple.fr", "CLIENT");
    poster("/api/auth/mot-de-passe-oublie", corpsEmail("oubli.max@exemple.fr"));
    String lien = dernierJetonPour("oubli.max@exemple.fr");

    HttpResponse<String> reponse = poster("/api/auth/reinitialisation", corpsReinit(lien, NOUVEAU));

    assertThat(reponse.statusCode()).isEqualTo(204);
    assertThat(requetes.envoyer("GET", "/api/utilisateurs/moi", null, session).statusCode())
        .isEqualTo(401);
    assertThat(connexion("oubli.max@exemple.fr", ComptesDeTest.MOT_DE_PASSE)).isEqualTo(400);
    assertThat(connexion("oubli.max@exemple.fr", NOUVEAU)).isEqualTo(200);
    assertThat(poster("/api/auth/reinitialisation", corpsReinit(lien, NOUVEAU)).statusCode())
        .isEqualTo(400);
  }

  @Test
  void un_lien_expire_ou_un_mot_de_passe_faible_sont_refuses() throws Exception {
    comptes.inscrireEtConnecter("oubli.zoe@exemple.fr", "CLIENT");
    poster("/api/auth/mot-de-passe-oublie", corpsEmail("oubli.zoe@exemple.fr"));
    String lien = dernierJetonPour("oubli.zoe@exemple.fr");

    assertThat(poster("/api/auth/reinitialisation", corpsReinit(lien, "court")).statusCode())
        .isEqualTo(400);
    jdbcTemplate.update(
        "UPDATE jeton_courriel SET expire_le = now() - interval '1 second'"
            + " WHERE usage = 'REINITIALISATION_MOT_DE_PASSE' AND utilise_le IS NULL"
            + " AND utilisateur_id = (SELECT id FROM utilisateur WHERE email = ?)",
        "oubli.zoe@exemple.fr");
    HttpResponse<String> expire = poster("/api/auth/reinitialisation", corpsReinit(lien, NOUVEAU));
    assertThat(expire.statusCode()).isEqualTo(400);
    assertThat(expire.body()).contains("Ce lien n'est plus valable").doesNotContain(lien);
  }

  @Test
  void un_compte_desactive_ne_recoit_aucun_lien() throws Exception {
    String jeton = comptes.inscrireEtConnecter("oubli.parti@exemple.fr", "CLIENT");
    requetes.envoyer("DELETE", "/api/utilisateurs/moi", null, jeton);
    int avant = pour("oubli.parti@exemple.fr").size();

    assertThat(
            poster("/api/auth/mot-de-passe-oublie", corpsEmail("oubli.parti@exemple.fr"))
                .statusCode())
        .isEqualTo(202);

    assertThat(pour("oubli.parti@exemple.fr")).hasSize(avant);
  }

  @Test
  void la_sixieme_demande_de_l_heure_depuis_une_adresse_est_refusee() throws Exception {
    String adresse = Visiteurs.nouvelleAdresse();
    for (int essai = 1; essai <= 5; essai++) {
      assertThat(
              posterDepuis(adresse, "/api/auth/mot-de-passe-oublie", corpsEmail("x@exemple.fr"))
                  .statusCode())
          .isEqualTo(202);
    }

    HttpResponse<String> refus =
        posterDepuis(adresse, "/api/auth/confirmation-email", corpsJeton("quelconque"));
    assertThat(refus.statusCode()).isEqualTo(429);
    assertThat(refus.headers().firstValue("Retry-After")).isPresent();
  }

  private HttpResponse<String> poster(String chemin, String corps) throws Exception {
    return requetes.envoyer("POST", chemin, corps, null);
  }

  private HttpResponse<String> posterDepuis(String adresse, String chemin, String corps)
      throws Exception {
    HttpRequest requete =
        Visiteurs.requeteDepuis(adresse, port, chemin)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corps))
            .build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }

  private String profil(String jeton) throws Exception {
    return requetes.envoyer("GET", "/api/utilisateurs/moi", null, jeton).body();
  }

  private int connexion(String email, String motDePasse) throws Exception {
    return poster(
            "/api/auth/connexion",
            "{\"email\":\"%s\",\"motDePasse\":\"%s\"}".formatted(email, motDePasse))
        .statusCode();
  }

  private List<String> empreintes() {
    return jdbcTemplate.queryForList("SELECT empreinte FROM jeton_courriel", String.class);
  }

  private static String corpsJeton(String jeton) {
    return "{\"jeton\":\"%s\"}".formatted(jeton);
  }

  private static String corpsEmail(String email) {
    return "{\"email\":\"%s\"}".formatted(email);
  }

  private static String corpsReinit(String jeton, String motDePasse) {
    return "{\"jeton\":\"%s\",\"motDePasse\":\"%s\"}".formatted(jeton, motDePasse);
  }
}
