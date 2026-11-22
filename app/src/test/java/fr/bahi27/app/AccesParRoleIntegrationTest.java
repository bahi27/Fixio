package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Un ADMIN ne peut pas utiliser les endpoints de self-service d'un client ou d'un artisan. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AccesParRoleIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void refuse_le_profil_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.profil@exemple.fr");

    assertThat(envoyer("GET", "/api/utilisateurs/moi", null, jeton).statusCode()).isEqualTo(403);
  }

  @Test
  void refuse_les_adresses_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.adresse@exemple.fr");

    HttpResponse<String> liste = envoyer("GET", "/api/utilisateurs/moi/adresses", null, jeton);

    assertThat(liste.statusCode()).isEqualTo(403);
    assertThat(liste.body()).contains("Acces refuse").contains("\"status\":403");
  }

  @Test
  void refuse_la_modification_du_profil_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.modification@exemple.fr");

    HttpResponse<String> reponse =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi",
            """
            {"email":"autre@exemple.fr","nom":"Autre","prenom":"Nom","telephone":null}
            """,
            jeton);

    assertThat(reponse.statusCode()).isEqualTo(403);
  }

  @Test
  void refuse_la_desactivation_du_compte_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.desactivation@exemple.fr");

    assertThat(envoyer("DELETE", "/api/utilisateurs/moi", null, jeton).statusCode()).isEqualTo(403);
  }

  @Test
  void refuse_le_changement_de_mot_de_passe_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.motdepasse@exemple.fr");

    HttpResponse<String> reponse =
        envoyer(
            "PUT",
            "/api/utilisateurs/moi/mot-de-passe",
            """
            {"ancienMotDePasse":"motdepasse-solide","nouveauMotDePasse":"nouveau-mot-de-passe"}
            """,
            jeton);

    assertThat(reponse.statusCode()).isEqualTo(403);
  }

  @Test
  void un_administrateur_peut_se_deconnecter_de_son_propre_jeton() throws Exception {
    String jeton = connecterAdministrateur("admin.deconnexion@exemple.fr");

    // La deconnexion ne touche qu'a son propre jeton : elle n'est pas reservee a un role.
    assertThat(envoyer("POST", "/api/auth/deconnexion", null, jeton).statusCode()).isEqualTo(204);
    assertThat(envoyer("POST", "/api/auth/deconnexion", null, jeton).statusCode()).isEqualTo(401);
  }

  @Test
  void refuse_tous_les_endpoints_d_adresse_a_un_administrateur() throws Exception {
    String jeton = connecterAdministrateur("admin.adresses@exemple.fr");
    String adresse =
        """
        {"rue":"1 rue Test","codePostal":"75001","ville":"Paris","pays":"France","parDefaut":false}
        """;

    assertThat(envoyer("POST", "/api/utilisateurs/moi/adresses", adresse, jeton).statusCode())
        .isEqualTo(403);
    assertThat(envoyer("PUT", "/api/utilisateurs/moi/adresses/1/defaut", null, jeton).statusCode())
        .isEqualTo(403);
    assertThat(envoyer("DELETE", "/api/utilisateurs/moi/adresses/1", null, jeton).statusCode())
        .isEqualTo(403);
  }

  private String connecterAdministrateur(String email) throws Exception {
    String motDePasse = "motdepasse-solide";
    utilisateurRepository.sauvegarder(
        new Utilisateur(
            email, passwordHasher.hacher(motDePasse), "Admin", "Super", null, Role.ADMIN));

    HttpResponse<String> connexion =
        envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"%s"}
            """
                .formatted(email, motDePasse),
            null);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }

  private HttpResponse<String> envoyer(String methode, String chemin, String corps, String jeton)
      throws Exception {
    HttpRequest.Builder constructeur =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin));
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
