package fr.bahi27.app;

import static fr.bahi27.app.support.FauxCourrielConfiguration.dernierJetonPour;
import static fr.bahi27.app.support.FauxCourrielConfiguration.pour;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Changer d'adresse e-mail : mot de passe exige, lien a la nouvelle adresse, sans profil. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ChangementEmailIntegrationTest {

  private static final String ROUTE = "/api/utilisateurs/moi/email";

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
  void l_adresse_change_seulement_au_clic_sur_le_lien_envoye_a_la_nouvelle() throws Exception {
    String jeton = comptes.inscrireEtConnecter("chg.ancien@exemple.fr", "CLIENT");

    HttpResponse<String> demande =
        changer(jeton, "chg.neuf@exemple.fr", ComptesDeTest.MOT_DE_PASSE);

    assertThat(demande.statusCode()).isEqualTo(202);
    assertThat(profil(jeton)).contains("chg.ancien@exemple.fr");
    String lien = dernierJetonPour("chg.neuf@exemple.fr");
    assertThat(confirmer(lien).statusCode()).isEqualTo(204);
    assertThat(profil(jeton)).contains("chg.neuf@exemple.fr").contains("\"emailConfirme\":true");
    assertThat(confirmer(lien).statusCode()).isEqualTo(400);
  }

  @Test
  void un_mauvais_mot_de_passe_ou_une_adresse_prise_n_envoient_rien() throws Exception {
    String jeton = comptes.inscrireEtConnecter("chg.lea@exemple.fr", "CLIENT");
    comptes.inscrireEtConnecter("chg.pris@exemple.fr", "CLIENT");

    HttpResponse<String> faux = changer(jeton, "chg.libre@exemple.fr", "pas-le-bon-mot");
    HttpResponse<String> pris = changer(jeton, "chg.pris@exemple.fr", ComptesDeTest.MOT_DE_PASSE);

    assertThat(faux.statusCode()).isEqualTo(400);
    assertThat(faux.body()).contains("Mot de passe incorrect").doesNotContain("motDePasse\":\"");
    assertThat(pris.statusCode()).isEqualTo(400);
    assertThat(pour("chg.libre@exemple.fr")).isEmpty();
    assertThat(pour("chg.pris@exemple.fr")).hasSize(1);
  }

  @Test
  void la_modification_du_profil_ne_change_plus_l_adresse() throws Exception {
    String jeton = comptes.inscrireEtConnecter("chg.paul@exemple.fr", "CLIENT");
    String corps = "{\"email\":\"chg.autre@exemple.fr\",\"nom\":\"Dupont\",\"prenom\":\"Paul\"}";

    HttpResponse<String> reponse = requetes.envoyer("PUT", "/api/utilisateurs/moi", corps, jeton);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(profil(jeton)).contains("chg.paul@exemple.fr");
  }

  @Test
  void sans_jeton_avec_un_jeton_expire_revoque_ou_un_compte_desactive_c_est_401() throws Exception {
    String corps = corps("chg.x@exemple.fr", ComptesDeTest.MOT_DE_PASSE);
    assertThat(requetes.envoyer("POST", ROUTE, corps, null).statusCode()).isEqualTo(401);

    String expire = comptes.inscrireEtConnecter("chg.expire@exemple.fr", "CLIENT");
    jdbcTemplate.update("UPDATE jeton SET expire_le = now() - interval '1 second'");
    assertThat(requetes.envoyer("POST", ROUTE, corps, expire).statusCode()).isEqualTo(401);

    String revoque = comptes.inscrireEtConnecter("chg.revoque@exemple.fr", "CLIENT");
    requetes.envoyer("POST", "/api/auth/deconnexion", null, revoque);
    assertThat(requetes.envoyer("POST", ROUTE, corps, revoque).statusCode()).isEqualTo(401);

    String desactive = comptes.inscrireEtConnecter("chg.desactive@exemple.fr", "CLIENT");
    requetes.envoyer("DELETE", "/api/utilisateurs/moi", null, desactive);
    assertThat(requetes.envoyer("POST", ROUTE, corps, desactive).statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> changer(String jeton, String email, String motDePasse)
      throws Exception {
    return requetes.envoyer("POST", ROUTE, corps(email, motDePasse), jeton);
  }

  private HttpResponse<String> confirmer(String lien) throws Exception {
    String corps = "{\"jeton\":\"%s\"}".formatted(lien);
    return requetes.envoyer("POST", "/api/auth/confirmation-email", corps, null);
  }

  private String profil(String jeton) throws Exception {
    return requetes.envoyer("GET", "/api/utilisateurs/moi", null, jeton).body();
  }

  private static String corps(String email, String motDePasse) {
    return "{\"email\":\"%s\",\"motDePasse\":\"%s\"}".formatted(email, motDePasse);
  }
}
