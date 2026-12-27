package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Recherche d'artisans : connecte, paginee, uniquement des profils verifies et des champs publics.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class RechercheArtisanIntegrationTest {

  private static final String MOT_DE_PASSE = "motdepasse-solide";
  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final Pattern PROFIL_ID = Pattern.compile("\\{\"id\":(\\d+)");
  private static final String SPECIALITE = "Fuite d'eau";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  private RequetesHttp requetes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
  }

  @Test
  void un_client_trouve_un_artisan_verifie_de_sa_ville() throws Exception {
    String email = "artisan.trouve@exemple.fr";
    String siret = SiretsDeTest.unique();
    Long profilId = creerProfil(email, siret, "Marseille");
    verifier(connecterAdministrateur("admin.trouve@exemple.fr"), profilId, "VERIFIE");

    String jetonClient = inscrireEtConnecter("client.trouve@exemple.fr", "CLIENT");
    HttpResponse<String> reponse = rechercher(jetonClient, "marseille", 0, 20);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body()).contains("Plomberie Durand").contains("Marseille");
    assertThat(reponse.body()).contains("\"nom\":\"Fuite d'eau\"");
    assertThat(reponse.body()).doesNotContain(siret).doesNotContain(email);
    assertThat(reponse.body())
        .doesNotContain("numeroSiret")
        .doesNotContain("utilisateurId")
        .doesNotContain("telephone")
        .doesNotContain("adresse");
  }

  @Test
  void un_artisan_en_attente_n_apparait_pas_dans_la_recherche() throws Exception {
    String email = "artisan.en.attente@exemple.fr";
    creerProfil(email, SiretsDeTest.unique(), "Nantes");

    String jetonClient = inscrireEtConnecter("client.attente@exemple.fr", "CLIENT");
    HttpResponse<String> reponse = rechercher(jetonClient, "Nantes", 0, 20);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body()).doesNotContain(email).doesNotContain("Plomberie Durand");
    assertThat(reponse.body()).contains("\"total\":0");
  }

  @Test
  void un_artisan_verifie_d_une_autre_ville_n_apparait_pas() throws Exception {
    Long profilId =
        creerProfil("artisan.autre.ville@exemple.fr", SiretsDeTest.unique(), "Villeurbanne");
    verifier(connecterAdministrateur("admin.autre.ville@exemple.fr"), profilId, "VERIFIE");

    String jetonClient = inscrireEtConnecter("client.autre.ville@exemple.fr", "CLIENT");
    HttpResponse<String> reponse = rechercher(jetonClient, "Marseille", 0, 20);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.body()).contains("\"total\":0");
  }

  @Test
  void la_recherche_est_paginee() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.pagination@exemple.fr");
    for (int numero = 1; numero <= 3; numero++) {
      Long profilId =
          creerProfil(
              "artisan.pagine." + numero + "@exemple.fr", SiretsDeTest.unique(), "Toulouse");
      verifier(jetonAdmin, profilId, "VERIFIE");
    }

    String jetonClient = inscrireEtConnecter("client.pagination@exemple.fr", "CLIENT");
    HttpResponse<String> premiere = rechercher(jetonClient, "Toulouse", 0, 2);
    HttpResponse<String> seconde = rechercher(jetonClient, "Toulouse", 1, 2);

    assertThat(premiere.statusCode()).isEqualTo(200);
    assertThat(premiere.body()).contains("\"taille\":2").contains("\"total\":3");
    assertThat(seconde.statusCode()).isEqualTo(200);
    assertThat(compterOccurrences(seconde.body(), "\"nomAffichage\"")).isEqualTo(1);
  }

  @Test
  void un_artisan_connecte_peut_aussi_chercher() throws Exception {
    String jetonArtisan = inscrireEtConnecter("artisan.curieux@exemple.fr", "ARTISAN");

    HttpResponse<String> reponse = rechercher(jetonArtisan, "Marseille", 0, 20);

    assertThat(reponse.statusCode()).isEqualTo(200);
  }

  @Test
  void refuse_une_recherche_sans_jeton() throws Exception {
    assertThat(rechercher(null, "Marseille", 0, 20).statusCode()).isEqualTo(401);
  }

  @Test
  void refuse_une_recherche_sans_ville_ou_sans_specialite() throws Exception {
    String jetonClient = inscrireEtConnecter("client.parametres@exemple.fr", "CLIENT");

    assertThat(rechercher(jetonClient, "  ", 0, 20).statusCode()).isEqualTo(400);
    HttpResponse<String> sansSpecialite =
        requetes.envoyer("GET", "/api/artisans?ville=Marseille", null, jetonClient);

    assertThat(sansSpecialite.statusCode()).isEqualTo(400);
    assertThat(sansSpecialite.body()).contains("La specialite recherchee est obligatoire");
  }

  @Test
  void refuse_une_taille_de_page_trop_grande() throws Exception {
    String jetonClient = inscrireEtConnecter("client.taille@exemple.fr", "CLIENT");

    HttpResponse<String> reponse = rechercher(jetonClient, "Marseille", 0, 51);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("ne peut pas depasser 50");
  }

  private HttpResponse<String> rechercher(String jeton, String ville, int page, int taille)
      throws Exception {
    String chemin =
        "/api/artisans?specialiteId=%s&ville=%s&page=%d&taille=%d"
            .formatted(
                identifiantSpecialite(SPECIALITE),
                URLEncoder.encode(ville, StandardCharsets.UTF_8),
                page,
                taille);
    return requetes.envoyer("GET", chemin, null, jeton);
  }

  private Long creerProfil(String email, String siret, String ville) throws Exception {
    String jeton = inscrireEtConnecter(email, "ARTISAN");
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            "/api/artisans/moi/profil",
            """
            {"nomAffichage":"Plomberie Durand","numeroSiret":"%s","villeIntervention":"%s","description":"Artisan disponible"}
            """
                .formatted(siret, ville),
            jeton);
    assertThat(creation.statusCode()).as("creation du profil de %s", email).isEqualTo(201);
    Matcher trouveur = PROFIL_ID.matcher(creation.body());
    assertThat(trouveur.find()).isTrue();
    Long profilId = Long.valueOf(trouveur.group(1));

    HttpResponse<String> specialites =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil/specialites",
            """
            {"specialites":[{"specialiteId":%s,"tarifHoraireIndicatifCentimes":4500,
             "anneesExperience":8}]}
            """
                .formatted(identifiantSpecialite(SPECIALITE)),
            jeton);
    assertThat(specialites.statusCode()).as("specialites de %s", email).isEqualTo(200);
    return profilId;
  }

  private HttpResponse<String> verifier(String jeton, Long profilId, String statut)
      throws Exception {
    return requetes.envoyer(
        "PUT",
        "/api/admin/artisans/" + profilId + "/verification",
        "{\"statut\":\"%s\"}".formatted(statut),
        jeton);
  }

  private String connecterAdministrateur(String email) throws Exception {
    utilisateurRepository.sauvegarder(
        new Utilisateur(
            email, passwordHasher.hacher(MOT_DE_PASSE), "Admin", "Super", null, Role.ADMIN));
    return connecter(email);
  }

  private String inscrireEtConnecter(String email, String role) throws Exception {
    HttpResponse<String> inscription =
        requetes.envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"%s","motDePasse":"%s","nom":"Test","prenom":"Compte","telephone":"0611223344","role":"%s"}
            """
                .formatted(email, MOT_DE_PASSE, role),
            null);
    assertThat(inscription.statusCode()).as("inscription de %s", email).isEqualTo(201);
    return connecter(email);
  }

  private String connecter(String email) throws Exception {
    HttpResponse<String> connexion =
        requetes.envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"%s"}
            """
                .formatted(email, MOT_DE_PASSE),
            null);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).as("jeton de %s", email).isTrue();
    return matcher.group(1);
  }

  private String identifiantSpecialite(String nom) throws Exception {
    HttpResponse<String> page = requetes.envoyer("GET", "/api/specialites?taille=50", null, null);
    Matcher trouveur =
        Pattern.compile("\\{\"id\":(\\d+),\"categorieId\":\\d+,\"nom\":\"" + nom + "\"")
            .matcher(page.body());
    assertThat(trouveur.find()).as("specialite %s", nom).isTrue();
    return trouveur.group(1);
  }

  private static int compterOccurrences(String texte, String motif) {
    return texte.split(Pattern.quote(motif), -1).length - 1;
  }
}
