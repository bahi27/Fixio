package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Le premier administrateur vient des variables d'environnement, jamais de l'API. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "bahi27.securite.admin-initial.email=Admin.Initial@Exemple.fr",
      "bahi27.securite.admin-initial.mot-de-passe=motdepasse-admin-solide"
    })
@Testcontainers
class AdminInitialIntegrationTest {

  private static final String EMAIL = "admin.initial@exemple.fr";
  private static final String MOT_DE_PASSE = "motdepasse-admin-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;

  @Test
  void cree_l_administrateur_au_demarrage_avec_un_mot_de_passe_hache() {
    Utilisateur admin = utilisateurRepository.trouverParEmail(EMAIL).orElseThrow();

    assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    assertThat(admin.getMotDePasseHash()).isNotEqualTo(MOT_DE_PASSE).startsWith("$2");
  }

  @Test
  void l_administrateur_cree_au_demarrage_peut_se_connecter() throws Exception {
    HttpResponse<String> connexion = connexion(EMAIL, MOT_DE_PASSE);

    assertThat(connexion.statusCode()).isEqualTo(200);
    assertThat(connexion.body()).contains("\"jeton\"");
  }

  @Test
  void l_api_refuse_toujours_de_creer_un_administrateur() throws Exception {
    HttpResponse<String> inscription =
        envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"pirate@exemple.fr","motDePasse":"motdepasse-solide","nom":"Pirate",
             "prenom":"Jean","telephone":null,"role":"ADMIN"}
            """,
            null);

    assertThat(inscription.statusCode()).isEqualTo(400);
    assertThat(utilisateurRepository.trouverParEmail("pirate@exemple.fr")).isEmpty();
  }

  private HttpResponse<String> connexion(String email, String motDePasse) throws Exception {
    return envoyer(
        "POST",
        "/api/auth/connexion",
        """
        {"email":"%s","motDePasse":"%s"}
        """
            .formatted(email, motDePasse),
        null);
  }

  private HttpResponse<String> envoyer(String methode, String chemin, String corps, String jeton)
      throws Exception {
    HttpRequest.Builder requete =
        HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + chemin))
            .header("Content-Type", "application/json")
            .method(
                methode,
                corps == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(corps));
    if (jeton != null) {
      requete.header("Authorization", "Bearer " + jeton);
    }
    return HttpClient.newHttpClient().send(requete.build(), HttpResponse.BodyHandlers.ofString());
  }
}
