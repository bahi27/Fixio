package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.Visiteurs;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AuthentificationIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void inscrit_un_client_et_normalise_l_email() throws Exception {
    HttpResponse<String> response =
        poster(
            "/api/auth/inscription",
            """
            {"email":"Jean.Nouveau@Exemple.fr","motDePasse":"motdepasse-solide",
             "nom":"Dupont","prenom":"Jean","telephone":"0600000000","role":"CLIENT"}
            """);

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat(response.body()).contains("\"email\":\"jean.nouveau@exemple.fr\"");
    assertThat(response.body()).doesNotContain("motDePasse");
    assertThat(response.body()).contains("\"role\":\"CLIENT\"");
  }

  @Test
  void refuse_un_email_deja_utilise() throws Exception {
    String corps =
        """
        {"email":"deja.pris@exemple.fr","motDePasse":"motdepasse-solide",
         "nom":"Dupont","prenom":"Jean","telephone":null,"role":"CLIENT"}
        """;
    poster("/api/auth/inscription", corps);

    HttpResponse<String> seconde = poster("/api/auth/inscription", corps);

    assertThat(seconde.statusCode()).isEqualTo(400);
    assertThat(seconde.body()).contains("Cet email est deja utilise");
  }

  @Test
  void refuse_le_role_admin_a_l_inscription() throws Exception {
    HttpResponse<String> response =
        poster(
            "/api/auth/inscription",
            """
            {"email":"futur.admin@exemple.fr","motDePasse":"motdepasse-solide",
             "nom":"Admin","prenom":"Moi","telephone":null,"role":"ADMIN"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
  }

  @Test
  void refuse_un_mot_de_passe_trop_court() throws Exception {
    HttpResponse<String> response =
        poster(
            "/api/auth/inscription",
            """
            {"email":"court@exemple.fr","motDePasse":"court",
             "nom":"Dupont","prenom":"Jean","telephone":null,"role":"CLIENT"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("au moins 12 caracteres");
  }

  @Test
  void refuse_un_email_invalide_avec_le_format_d_erreur_unique() throws Exception {
    HttpResponse<String> response =
        poster(
            "/api/auth/inscription",
            """
            {"email":"sans-arobase","motDePasse":"motdepasse-solide",
             "nom":"Dupont","prenom":"Jean","telephone":null,"role":"CLIENT"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("validationErrors").contains("email");
  }

  @Test
  void un_artisan_sans_telephone_n_est_pas_inscrit() throws Exception {
    HttpResponse<String> response =
        poster(
            "/api/auth/inscription",
            """
            {"email":"artisan.muet@exemple.fr","motDePasse":"motdepasse-solide",
             "nom":"Dupont","prenom":"Jean","telephone":null,"role":"ARTISAN"}
            """);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("telephone est obligatoire");
  }

  @Test
  void connecte_avec_les_bons_identifiants_et_delivre_un_jeton() throws Exception {
    poster(
        "/api/auth/inscription",
        """
        {"email":"connexion@exemple.fr","motDePasse":"motdepasse-solide",
         "nom":"Dupont","prenom":"Jean","telephone":"0611223344","role":"ARTISAN"}
        """);

    HttpResponse<String> response =
        poster(
            "/api/auth/connexion",
            """
            {"email":"connexion@exemple.fr","motDePasse":"motdepasse-solide"}
            """);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("\"jeton\":\"");
    assertThat(response.body()).doesNotContain("motdepasse-solide");
  }

  @Test
  void refuse_un_mauvais_mot_de_passe_avec_le_meme_message_qu_un_email_inconnu() throws Exception {
    poster(
        "/api/auth/inscription",
        """
        {"email":"echec@exemple.fr","motDePasse":"motdepasse-solide",
         "nom":"Dupont","prenom":"Jean","telephone":null,"role":"CLIENT"}
        """);

    HttpResponse<String> mauvaisMotDePasse =
        poster(
            "/api/auth/connexion",
            """
            {"email":"echec@exemple.fr","motDePasse":"mauvais-mot-de-passe"}
            """);
    HttpResponse<String> emailInconnu =
        poster(
            "/api/auth/connexion",
            """
            {"email":"inconnu@exemple.fr","motDePasse":"motdepasse-solide"}
            """);

    assertThat(mauvaisMotDePasse.statusCode()).isEqualTo(400);
    assertThat(emailInconnu.statusCode()).isEqualTo(400);
    assertThat(mauvaisMotDePasse.body()).contains("Email ou mot de passe incorrect");
    assertThat(emailInconnu.body()).contains("Email ou mot de passe incorrect");
  }

  @Test
  void refuse_l_acces_a_une_route_api_sans_jeton() throws Exception {
    HttpResponse<String> response = get("/api/utilisateurs/moi");

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.body()).contains("Authentification requise");
  }

  @Test
  void refuse_un_jeton_invente() throws Exception {
    HttpRequest requete =
        Visiteurs.requete(port, "/api/utilisateurs/moi")
            .header("Authorization", "Bearer jeton-invente")
            .GET()
            .build();

    HttpResponse<String> response =
        HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());

    assertThat(response.statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> poster(String chemin, String corps) throws Exception {
    HttpRequest requete =
        Visiteurs.requete(port, chemin)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corps))
            .build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> get(String chemin) throws Exception {
    HttpRequest requete = Visiteurs.requete(port, chemin).GET().build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
