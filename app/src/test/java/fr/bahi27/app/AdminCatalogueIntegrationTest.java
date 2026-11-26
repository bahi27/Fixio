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

/** Administration du catalogue : role ADMIN obligatoire, noms uniques et validation des corps. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminCatalogueIntegrationTest {

  private static final String MOT_DE_PASSE = "motdepasse-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void l_administrateur_cree_une_categorie_visible_par_tous() throws Exception {
    String jeton = connecterAdministrateur("admin.catalogue.creation@exemple.fr");

    HttpResponse<String> creation =
        envoyer(
            "POST",
            "/api/admin/categories",
            """
            {"nom":"Zinguerie","description":"Gouttieres et toitures"}
            """,
            jeton);

    assertThat(creation.statusCode()).isEqualTo(201);
    assertThat(creation.body()).contains("\"nom\":\"Zinguerie\"");
    assertThat(envoyer("GET", "/api/categories?taille=50", null, null).body())
        .contains("Zinguerie");
  }

  @Test
  void l_administrateur_modifie_une_categorie() throws Exception {
    String jeton = connecterAdministrateur("admin.catalogue.modification@exemple.fr");
    String categorieId = identifiantCategorie("Plomberie");

    HttpResponse<String> modification =
        envoyer(
            "PUT",
            "/api/admin/categories/" + categorieId,
            """
            {"nom":"Plomberie","description":"Reseaux d'eau et de chauffage"}
            """,
            jeton);

    assertThat(modification.statusCode()).isEqualTo(200);
    assertThat(modification.body()).contains("Reseaux d'eau et de chauffage");
  }

  @Test
  void refuse_un_nom_de_categorie_deja_utilise() throws Exception {
    String jeton = connecterAdministrateur("admin.catalogue.doublon@exemple.fr");

    HttpResponse<String> creation =
        envoyer("POST", "/api/admin/categories", "{\"nom\":\"Plomberie\"}", jeton);

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("Une categorie porte deja ce nom");
  }

  @Test
  void refuse_un_corps_invalide() throws Exception {
    String jeton = connecterAdministrateur("admin.catalogue.invalide@exemple.fr");

    HttpResponse<String> creation =
        envoyer("POST", "/api/admin/categories", "{\"nom\":\"\"}", jeton);

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("Le nom de la categorie est obligatoire");
  }

  @Test
  void refuse_la_modification_d_une_categorie_inconnue() throws Exception {
    String jeton = connecterAdministrateur("admin.catalogue.inconnue@exemple.fr");

    HttpResponse<String> modification =
        envoyer("PUT", "/api/admin/categories/999999", "{\"nom\":\"Inexistante\"}", jeton);

    assertThat(modification.statusCode()).isEqualTo(400);
    assertThat(modification.body()).contains("Categorie introuvable");
  }

  @Test
  void l_administrateur_cree_puis_modifie_une_specialite() throws Exception {
    String jeton = connecterAdministrateur("admin.specialite@exemple.fr");
    String categorieId = identifiantCategorie("Plomberie");

    HttpResponse<String> creation =
        envoyer(
            "POST",
            "/api/admin/specialites",
            """
            {"categorieId":%s,"nom":"Recherche de fuite","description":"Detection"}
            """
                .formatted(categorieId),
            jeton);
    String specialiteId = extraire(creation.body(), "\\{\"id\":(\\d+)");

    HttpResponse<String> modification =
        envoyer(
            "PUT",
            "/api/admin/specialites/" + specialiteId,
            """
            {"nom":"Recherche de fuite","description":"Detection et reparation"}
            """,
            jeton);

    assertThat(creation.statusCode()).isEqualTo(201);
    assertThat(modification.statusCode()).isEqualTo(200);
    assertThat(modification.body()).contains("Detection et reparation");
    assertThat(envoyer("GET", "/api/specialites?taille=50", null, null).body())
        .contains("Recherche de fuite");
  }

  @Test
  void refuse_une_specialite_dans_une_categorie_inconnue() throws Exception {
    String jeton = connecterAdministrateur("admin.specialite.inconnue@exemple.fr");

    HttpResponse<String> creation =
        envoyer(
            "POST",
            "/api/admin/specialites",
            """
            {"categorieId":999999,"nom":"Fantome"}
            """,
            jeton);

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("Categorie introuvable");
  }

  @Test
  void refuse_une_specialite_en_double_dans_la_meme_categorie() throws Exception {
    String jeton = connecterAdministrateur("admin.specialite.doublon@exemple.fr");
    String categorieId = identifiantCategorie("Plomberie");

    HttpResponse<String> creation =
        envoyer(
            "POST",
            "/api/admin/specialites",
            """
            {"categorieId":%s,"nom":"Fuite d'eau"}
            """
                .formatted(categorieId),
            jeton);

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("Cette specialite existe deja dans cette categorie");
  }

  @Test
  void un_artisan_ne_peut_pas_administrer_le_catalogue() throws Exception {
    String jeton = inscrireEtConnecter("artisan.catalogue@exemple.fr", "ARTISAN");

    assertThat(
            envoyer("POST", "/api/admin/categories", "{\"nom\":\"Interdite\"}", jeton).statusCode())
        .isEqualTo(403);
    assertThat(
            envoyer(
                    "POST",
                    "/api/admin/specialites",
                    "{\"categorieId\":1,\"nom\":\"Interdite\"}",
                    jeton)
                .statusCode())
        .isEqualTo(403);
  }

  @Test
  void un_client_ne_peut_pas_administrer_le_catalogue() throws Exception {
    String jeton = inscrireEtConnecter("client.catalogue@exemple.fr", "CLIENT");

    assertThat(
            envoyer("PUT", "/api/admin/categories/1", "{\"nom\":\"Interdite\"}", jeton)
                .statusCode())
        .isEqualTo(403);
    assertThat(
            envoyer("PUT", "/api/admin/specialites/1", "{\"nom\":\"Interdite\"}", jeton)
                .statusCode())
        .isEqualTo(403);
  }

  @Test
  void sans_jeton_l_administration_du_catalogue_est_fermee() throws Exception {
    assertThat(
            envoyer("POST", "/api/admin/categories", "{\"nom\":\"Interdite\"}", null).statusCode())
        .isEqualTo(401);
    assertThat(envoyer("POST", "/api/admin/specialites", "{}", null).statusCode()).isEqualTo(401);
  }

  private String connecterAdministrateur(String email) throws Exception {
    utilisateurRepository.sauvegarder(
        new Utilisateur(
            email, passwordHasher.hacher(MOT_DE_PASSE), "Admin", "Super", null, Role.ADMIN));
    return connecter(email);
  }

  private String inscrireEtConnecter(String email, String role) throws Exception {
    HttpResponse<String> inscription =
        envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"%s","motDePasse":"%s","nom":"Test","prenom":"Compte",
             "telephone":null,"role":"%s"}
            """
                .formatted(email, MOT_DE_PASSE, role),
            null);
    assertThat(inscription.statusCode()).isEqualTo(201);
    return connecter(email);
  }

  private String connecter(String email) throws Exception {
    HttpResponse<String> connexion =
        envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"%s"}
            """
                .formatted(email, MOT_DE_PASSE),
            null);
    return extraire(connexion.body(), "\\\"jeton\\\":\\\"([^\\\"]+)\\\"");
  }

  private String identifiantCategorie(String nom) throws Exception {
    String corps = envoyer("GET", "/api/categories?taille=50", null, null).body();
    return extraire(corps, "\\{\"id\":(\\d+),\"nom\":\"" + Pattern.quote(nom) + "\"");
  }

  private String extraire(String corps, String motif) {
    Matcher matcher = Pattern.compile(motif).matcher(corps);
    assertThat(matcher.find()).as("motif %s introuvable dans %s", motif, corps).isTrue();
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
