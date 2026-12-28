package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.Role;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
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

/** Verification d'un artisan : role ADMIN, VERIFIE ou REFUSE, et une seule transition possible. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdminArtisanIntegrationTest {

  private static final String LISTE = "/api/admin/artisans";
  private static final String MOT_DE_PASSE = "motdepasse-solide";
  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final Pattern PROFIL_ID = Pattern.compile("\\{\"id\":(\\d+)");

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
  void l_administrateur_verifie_un_artisan_en_attente() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.verifie@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.a.verifier@exemple.fr");

    HttpResponse<String> verification = verifier(jetonAdmin, profilId, "VERIFIE");

    assertThat(verification.statusCode()).isEqualTo(200);
    assertThat(verification.body()).contains("\"statutVerification\":\"VERIFIE\"");
  }

  @Test
  void l_administrateur_liste_les_artisans_en_attente_sans_leurs_coordonnees() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.liste@exemple.fr");
    Long traite = creerProfilArtisan("artisan.traite@exemple.fr");
    Long enAttente = creerProfilArtisan("artisan.liste@exemple.fr");
    verifier(jetonAdmin, traite, "VERIFIE");

    HttpResponse<String> liste = requetes.envoyer("GET", LISTE + "?taille=50", null, jetonAdmin);

    assertThat(liste.statusCode()).isEqualTo(200);
    assertThat(liste.body())
        .contains("{\"id\":" + enAttente + ",")
        .doesNotContain("{\"id\":" + traite + ",", "@exemple.fr", "telephone", "email");
    assertThat(requetes.envoyer("GET", LISTE + "?statut=VERIFIE", null, jetonAdmin).body())
        .contains("{\"id\":" + traite + ",");
  }

  @Test
  void l_administrateur_lit_un_profil_meme_deja_traite_sans_ses_coordonnees() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.profil@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.profil@exemple.fr");
    verifier(jetonAdmin, profilId, "VERIFIE");
    String artisan = inscrireEtConnecter("artisan.lecteur@exemple.fr", "ARTISAN");
    String chemin = LISTE + "/" + profilId;

    HttpResponse<String> detail = requetes.envoyer("GET", chemin, null, jetonAdmin);

    assertThat(detail.statusCode()).isEqualTo(200);
    assertThat(detail.body())
        .contains("{\"id\":" + profilId + ",", "\"statutVerification\":\"VERIFIE\"")
        .doesNotContain("@exemple.fr", "telephone", "email");
    assertThat(requetes.envoyer("GET", LISTE + "/999999", null, jetonAdmin).statusCode())
        .isEqualTo(404);
    assertThat(requetes.envoyer("GET", chemin, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", chemin, null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void la_liste_des_artisans_est_reservee_a_l_administrateur_et_bornee() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.borne@exemple.fr");
    String client = inscrireEtConnecter("client.liste@exemple.fr", "CLIENT");
    String artisan = inscrireEtConnecter("artisan.curieux@exemple.fr", "ARTISAN");

    assertThat(requetes.envoyer("GET", LISTE, null, null).statusCode()).isEqualTo(401);
    assertThat(requetes.envoyer("GET", LISTE, null, client).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", LISTE, null, artisan).statusCode()).isEqualTo(403);
    assertThat(requetes.envoyer("GET", LISTE + "?taille=51", null, jetonAdmin).statusCode())
        .isEqualTo(400);
    assertThat(requetes.envoyer("GET", LISTE + "?statut=RIEN", null, jetonAdmin).statusCode())
        .isEqualTo(400);
  }

  @Test
  void l_administrateur_refuse_un_artisan_en_attente() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.refuse@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.a.refuser@exemple.fr");

    HttpResponse<String> verification = verifier(jetonAdmin, profilId, "REFUSE");

    assertThat(verification.statusCode()).isEqualTo(200);
    assertThat(verification.body()).contains("\"statutVerification\":\"REFUSE\"");
  }

  @Test
  void un_artisan_deja_verifie_ne_change_plus_de_statut() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.transition@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.deja.verifie@exemple.fr");
    verifier(jetonAdmin, profilId, "VERIFIE");

    HttpResponse<String> seconde = verifier(jetonAdmin, profilId, "REFUSE");

    assertThat(seconde.statusCode()).isEqualTo(400);
  }

  @Test
  void refuse_un_statut_cible_absent_ou_inconnu() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.statut@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.statut@exemple.fr");

    assertThat(verifier(jetonAdmin, profilId, "EN_ATTENTE").statusCode()).isEqualTo(400);
    assertThat(verifier(jetonAdmin, profilId, null).statusCode()).isEqualTo(400);
  }

  @Test
  void refuse_un_profil_inexistant() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.absent@exemple.fr");

    HttpResponse<String> verification = verifier(jetonAdmin, 999999L, "VERIFIE");

    assertThat(verification.statusCode()).isEqualTo(404);
    assertThat(verification.body()).contains("Profil artisan introuvable");
  }

  @Test
  void un_artisan_ne_peut_pas_verifier_un_profil() throws Exception {
    String jetonIntrus = inscrireEtConnecter("artisan.verificateur@exemple.fr", "ARTISAN");
    Long profilId = creerProfilArtisan("artisan.cible@exemple.fr");

    assertThat(verifier(jetonIntrus, profilId, "VERIFIE").statusCode()).isEqualTo(403);
  }

  @Test
  void un_client_ne_peut_pas_verifier_un_profil() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.avant.client@exemple.fr");
    Long profilId = creerProfilArtisan("artisan.avant.client@exemple.fr");
    String jetonClient = inscrireEtConnecter("client.verificateur@exemple.fr", "CLIENT");

    assertThat(verifier(jetonClient, profilId, "VERIFIE").statusCode()).isEqualTo(403);
    assertThat(verifier(jetonAdmin, profilId, "VERIFIE").statusCode()).isEqualTo(200);
  }

  @Test
  void sans_jeton_la_verification_est_fermee() throws Exception {
    assertThat(verifier(null, 1L, "VERIFIE").statusCode()).isEqualTo(401);
  }

  @Test
  void un_artisan_verifie_repasse_en_attente_s_il_change_de_siret() throws Exception {
    String jetonAdmin = connecterAdministrateur("admin.siret@exemple.fr");
    String jetonArtisan = inscrireEtConnecter("artisan.siret.change@exemple.fr", "ARTISAN");
    Long profilId = creerProfilArtisan("artisan.siret.change@exemple.fr", jetonArtisan);
    verifier(jetonAdmin, profilId, "VERIFIE");

    HttpResponse<String> changement =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil/siret",
            "{\"numeroSiret\":\"%s\"}".formatted(SiretsDeTest.unique()),
            jetonArtisan);

    assertThat(changement.statusCode()).isEqualTo(200);
    assertThat(changement.body()).contains("\"statutVerification\":\"EN_ATTENTE\"");
  }

  private Long creerProfilArtisan(String email) throws Exception {
    return creerProfilArtisan(email, inscrireEtConnecter(email, "ARTISAN"));
  }

  private Long creerProfilArtisan(String email, String jeton) throws Exception {
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            "/api/artisans/moi/profil",
            """
            {"nomAffichage":"Plomberie Durand","numeroSiret":"%s","villeIntervention":"Marseille","description":"Artisan disponible"}
            """
                .formatted(SiretsDeTest.unique()),
            jeton);
    assertThat(creation.statusCode()).as("creation du profil de %s", email).isEqualTo(201);
    Matcher trouveur = PROFIL_ID.matcher(creation.body());
    assertThat(trouveur.find()).isTrue();
    return Long.valueOf(trouveur.group(1));
  }

  private HttpResponse<String> verifier(String jeton, Long profilId, String statut)
      throws Exception {
    // Un refus exige un motif : il est lu par l'artisan.
    String motif = "REFUSE".equals(statut) ? ",\"motif\":\"Kbis illisible\"" : "";
    String corps = statut == null ? "{}" : "{\"statut\":\"%s\"%s}".formatted(statut, motif);
    return requetes.envoyer(
        "PUT", "/api/admin/artisans/" + profilId + "/verification", corps, jeton);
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
}
