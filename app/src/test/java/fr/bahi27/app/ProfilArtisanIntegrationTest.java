package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiretsDeTest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Un artisan cree et gere son propre profil ; personne d'autre n'y accede. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ProfilArtisanIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final String MOT_DE_PASSE = "motdepasse-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  private RequetesHttp requetes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
  }

  @Test
  void cree_son_profil_en_attente_de_verification() throws Exception {
    String jeton = inscrireEtConnecter("artisan.creation@exemple.fr", "ARTISAN");

    HttpResponse<String> creation = creerProfil(jeton, SiretsDeTest.unique(), "Marseille");

    assertThat(creation.statusCode()).isEqualTo(201);
    assertThat(creation.body())
        .contains("\"statutVerification\":\"EN_ATTENTE\"")
        .contains("\"villeIntervention\":\"Marseille\"");
  }

  @Test
  void refuse_un_siret_invalide() throws Exception {
    String jeton = inscrireEtConnecter("artisan.siret.invalide@exemple.fr", "ARTISAN");

    HttpResponse<String> creation = creerProfil(jeton, "12345678901234", "Marseille");

    assertThat(creation.statusCode()).isEqualTo(400);
    assertThat(creation.body()).contains("SIRET");
  }

  @Test
  void refuse_un_second_profil_pour_le_meme_utilisateur() throws Exception {
    String jeton = inscrireEtConnecter("artisan.double@exemple.fr", "ARTISAN");
    creerProfil(jeton, SiretsDeTest.unique(), "Marseille");

    HttpResponse<String> second = creerProfil(jeton, SiretsDeTest.unique(), "Lyon");

    assertThat(second.statusCode()).isEqualTo(400);
    assertThat(second.body()).contains("deja un profil artisan");
  }

  @Test
  void refuse_un_siret_deja_pris_par_un_autre_artisan() throws Exception {
    String premier = inscrireEtConnecter("artisan.siret.un@exemple.fr", "ARTISAN");
    String second = inscrireEtConnecter("artisan.siret.deux@exemple.fr", "ARTISAN");
    String siret = SiretsDeTest.unique();
    creerProfil(premier, siret, "Marseille");

    HttpResponse<String> refus = creerProfil(second, siret, "Lyon");

    assertThat(refus.statusCode()).isEqualTo(400);
    assertThat(refus.body()).contains("SIRET");
  }

  @Test
  void un_client_ne_peut_pas_creer_de_profil_artisan() throws Exception {
    String jeton = inscrireEtConnecter("client.refuse@exemple.fr", "CLIENT");

    HttpResponse<String> reponse = creerProfil(jeton, SiretsDeTest.unique(), "Marseille");

    assertThat(reponse.statusCode()).isEqualTo(403);
  }

  @Test
  void sans_jeton_aucune_route_du_profil_artisan_ne_repond() throws Exception {
    assertThat(
            requetes
                .envoyer("POST", "/api/artisans/moi/profil", corps(SiretsDeTest.unique()), null)
                .statusCode())
        .isEqualTo(401);
    assertThat(requetes.envoyer("GET", "/api/artisans/moi/profil", null, null).statusCode())
        .isEqualTo(401);
    assertThat(requetes.envoyer("PUT", "/api/artisans/moi/profil", "{}", null).statusCode())
        .isEqualTo(401);
    assertThat(requetes.envoyer("PUT", "/api/artisans/moi/profil/siret", "{}", null).statusCode())
        .isEqualTo(401);
    assertThat(
            requetes
                .envoyer("PUT", "/api/artisans/moi/profil/specialites", "{}", null)
                .statusCode())
        .isEqualTo(401);
  }

  @Test
  void modifie_son_profil_et_ses_specialites() throws Exception {
    String jeton = inscrireEtConnecter("artisan.modifie@exemple.fr", "ARTISAN");
    creerProfil(jeton, SiretsDeTest.unique(), "Marseille");
    String specialiteId = identifiantSpecialite("Fuite d'eau");

    HttpResponse<String> specialites =
        requetes.envoyer(
            "PUT", "/api/artisans/moi/profil/specialites", specialites(specialiteId), jeton);
    HttpResponse<String> modification =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil",
            """
            {"nomAffichage":"Plomberie Durand","villeIntervention":"Lyon","description":"Plombier chauffagiste","disponible":false}
            """,
            jeton);

    assertThat(specialites.statusCode()).isEqualTo(200);
    assertThat(specialites.body()).contains("\"tarifHoraireIndicatifCentimes\":4500");
    assertThat(modification.statusCode()).isEqualTo(200);
    assertThat(modification.body()).contains("Lyon").contains("\"disponible\":false");
  }

  @Test
  void refuse_une_specialite_inexistante() throws Exception {
    String jeton = inscrireEtConnecter("artisan.specialite.inconnue@exemple.fr", "ARTISAN");
    creerProfil(jeton, SiretsDeTest.unique(), "Marseille");

    HttpResponse<String> reponse =
        requetes.envoyer(
            "PUT", "/api/artisans/moi/profil/specialites", specialites("999999"), jeton);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("Specialite introuvable");
  }

  @Test
  void refuse_un_tarif_nul() throws Exception {
    String jeton = inscrireEtConnecter("artisan.tarif@exemple.fr", "ARTISAN");
    creerProfil(jeton, SiretsDeTest.unique(), "Marseille");
    String specialiteId = identifiantSpecialite("Fuite d'eau");

    HttpResponse<String> reponse =
        requetes.envoyer(
            "PUT",
            "/api/artisans/moi/profil/specialites",
            """
            {"specialites":[{"specialiteId":%s,"tarifHoraireIndicatifCentimes":0,
             "anneesExperience":3}]}
            """
                .formatted(specialiteId),
            jeton);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("tarifHoraireIndicatifCentimes");
  }

  @Test
  void l_experience_est_obligatoire_et_son_absence_ne_vaut_pas_zero() throws Exception {
    String jeton = inscrireEtConnecter("artisan.experience@exemple.fr", "ARTISAN");
    creerProfil(jeton, SiretsDeTest.unique(), "Marseille");
    String sansExperience =
        """
        {"specialites":[{"specialiteId":%s,"tarifHoraireIndicatifCentimes":4500}]}
        """
            .formatted(identifiantSpecialite("Fuite d'eau"));

    HttpResponse<String> reponse =
        requetes.envoyer("PUT", "/api/artisans/moi/profil/specialites", sansExperience, jeton);

    assertThat(reponse.statusCode()).isEqualTo(400);
    assertThat(reponse.body()).contains("anneesExperience");
  }

  @Test
  void un_artisan_ne_voit_ni_ne_modifie_le_profil_d_un_autre() throws Exception {
    String premier = inscrireEtConnecter("artisan.un@exemple.fr", "ARTISAN");
    String second = inscrireEtConnecter("artisan.deux@exemple.fr", "ARTISAN");
    String siretPremier = SiretsDeTest.unique();
    String siretSecond = SiretsDeTest.unique();
    creerProfil(premier, siretPremier, "Marseille");
    creerProfil(second, siretSecond, "Lyon");

    HttpResponse<String> consultation =
        requetes.envoyer("GET", "/api/artisans/moi/profil", null, second);

    assertThat(consultation.statusCode()).isEqualTo(200);
    assertThat(consultation.body()).contains(siretSecond).doesNotContain(siretPremier);
  }

  private HttpResponse<String> creerProfil(String jeton, String siret, String ville)
      throws Exception {
    return requetes.envoyer("POST", "/api/artisans/moi/profil", corps(siret, ville), jeton);
  }

  private static String corps(String siret) {
    return corps(siret, "Marseille");
  }

  private static String corps(String siret, String ville) {
    return """
        {"nomAffichage":"Plomberie Durand","numeroSiret":"%s","villeIntervention":"%s","description":"Artisan disponible"}
        """
        .formatted(siret, ville);
  }

  private static String specialites(String specialiteId) {
    return """
        {"specialites":[{"specialiteId":%s,"tarifHoraireIndicatifCentimes":4500,
         "anneesExperience":8}]}
        """
        .formatted(specialiteId);
  }

  private String identifiantSpecialite(String nom) throws Exception {
    HttpResponse<String> page = requetes.envoyer("GET", "/api/specialites?taille=50", null, null);
    Matcher trouveur =
        Pattern.compile("\\{\"id\":(\\d+),\"categorieId\":\\d+,\"nom\":\"" + nom + "\"")
            .matcher(page.body());
    assertThat(trouveur.find()).isTrue();
    return trouveur.group(1);
  }

  private String inscrireEtConnecter(String email, String role) throws Exception {
    HttpResponse<String> inscription =
        requetes.envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"%s","motDePasse":"%s","nom":"Dupont","prenom":"Jean","telephone":"0611223344","role":"%s"}
            """
                .formatted(email, MOT_DE_PASSE, role),
            null);
    assertThat(inscription.statusCode()).isEqualTo(201);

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
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }
}
