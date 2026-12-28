package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.Visiteurs;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ProfilIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void consulte_son_propre_profil() throws Exception {
    String jeton = inscrireEtConnecter("profil.consulte@exemple.fr");

    HttpResponse<String> response = get("/api/utilisateurs/moi", jeton);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("profil.consulte@exemple.fr");
    assertThat(response.body()).doesNotContain("motDePasse");
  }

  @Test
  void ne_voit_pas_le_profil_d_un_autre_utilisateur() throws Exception {
    inscrireEtConnecter("autre.personne@exemple.fr");
    String monJeton = inscrireEtConnecter("moi.meme@exemple.fr");

    HttpResponse<String> response = get("/api/utilisateurs/moi", monJeton);

    assertThat(response.body()).contains("moi.meme@exemple.fr");
    assertThat(response.body()).doesNotContain("autre.personne@exemple.fr");
  }

  @Test
  void modifie_son_profil() throws Exception {
    String jeton = inscrireEtConnecter("profil.modifie@exemple.fr");

    HttpResponse<String> response =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi",
            """
            {"email":"profil.modifie@exemple.fr","nom":"Martin","prenom":"Alice",
             "telephone":"0600000000"}
            """,
            jeton);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("\"nom\":\"Martin\"").contains("\"prenom\":\"Alice\"");
    assertThat(get("/api/utilisateurs/moi", jeton).body()).contains("0600000000");
  }

  @Test
  void refuse_de_changer_l_email_par_le_profil_sans_reveler_s_il_est_pris() throws Exception {
    inscrireEtConnecter("deja.pris@exemple.fr");
    String jeton = inscrireEtConnecter("jaloux@exemple.fr");

    HttpResponse<String> response =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi",
            """
            {"email":"deja.pris@exemple.fr","nom":"Dupont","prenom":"Jean","telephone":null}
            """,
            jeton);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body())
        .contains("Changez d'adresse e-mail avec votre mot de passe")
        .doesNotContain("deja utilise");
  }

  @Test
  void refuse_une_modification_invalide() throws Exception {
    String jeton = inscrireEtConnecter("profil.invalide@exemple.fr");

    HttpResponse<String> response =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi",
            """
            {"email":"profil.invalide@exemple.fr","nom":"  ","prenom":"Jean","telephone":null}
            """,
            jeton);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("validationErrors");
  }

  @Test
  void refuse_la_modification_sans_jeton() throws Exception {
    HttpResponse<String> response =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi",
            """
            {"email":"sans.jeton@exemple.fr","nom":"Dupont","prenom":"Jean","telephone":null}
            """,
            null);

    assertThat(response.statusCode()).isEqualTo(401);
  }

  @Test
  void desactive_son_compte_puis_ne_peut_plus_se_connecter() throws Exception {
    String email = "desactivation@exemple.fr";
    String jeton = inscrireEtConnecter(email);

    HttpResponse<String> suppression = envoyer("DELETE", "/api/utilisateurs/moi", null, jeton);
    HttpResponse<String> connexion =
        envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"motdepasse-solide"}
            """
                .formatted(email),
            null);

    assertThat(suppression.statusCode()).isEqualTo(204);
    assertThat(connexion.statusCode()).isEqualTo(400);
    assertThat(connexion.body()).contains("Ce compte n'est pas actif");
  }

  @Test
  void le_jeton_est_revoque_apres_la_desactivation() throws Exception {
    String jeton = inscrireEtConnecter("revocation@exemple.fr");

    envoyer("DELETE", "/api/utilisateurs/moi", null, jeton);
    HttpResponse<String> consultation = get("/api/utilisateurs/moi", jeton);

    assertThat(consultation.statusCode()).isEqualTo(401);
  }

  @Test
  void refuse_la_desactivation_sans_jeton() throws Exception {
    HttpResponse<String> response = envoyer("DELETE", "/api/utilisateurs/moi", null, null);

    assertThat(response.statusCode()).isEqualTo(401);
  }

  private String inscrireEtConnecter(String email) throws Exception {
    String inscription =
        """
        {"email":"%s","motDePasse":"motdepasse-solide","nom":"Dupont","prenom":"Jean",
         "telephone":null,"role":"CLIENT"}
        """
            .formatted(email);
    HttpResponse<String> creation = envoyer("POST", "/api/auth/inscription", inscription, null);
    assertThat(creation.statusCode()).isEqualTo(201);

    HttpResponse<String> connexion =
        envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"motdepasse-solide"}
            """
                .formatted(email),
            null);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }

  private HttpResponse<String> get(String chemin, String jeton) throws Exception {
    return envoyer("GET", chemin, null, jeton);
  }

  private HttpResponse<String> envoyer(String methode, String chemin, String corps, String jeton)
      throws Exception {
    HttpRequest.Builder constructeur = Visiteurs.requete(port, chemin);
    if (jeton != null) {
      constructeur.header("Authorization", "Bearer " + jeton);
    }
    if (corps == null) {
      constructeur.method(methode, HttpRequest.BodyPublishers.noBody());
    } else {
      constructeur.header("Content-Type", "application/json");
      constructeur.method(methode, HttpRequest.BodyPublishers.ofString(corps));
    }
    return HttpClient.newHttpClient()
        .send(constructeur.build(), HttpResponse.BodyHandlers.ofString());
  }
}
