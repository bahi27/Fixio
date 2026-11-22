package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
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

/** Deconnexion et changement de mot de passe : les jetons presentes cessent de valoir. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class DeconnexionEtMotDePasseIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final String MOT_DE_PASSE = "motdepasse-solide";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void la_deconnexion_revoque_le_jeton_courant() throws Exception {
    String email = "deconnexion@exemple.fr";
    String jeton = inscrireEtConnecter(email);

    HttpResponse<String> deconnexion = envoyer("POST", "/api/auth/deconnexion", null, jeton);
    HttpResponse<String> apres = get("/api/utilisateurs/moi", jeton);

    assertThat(deconnexion.statusCode()).isEqualTo(204);
    assertThat(apres.statusCode()).isEqualTo(401);
  }

  @Test
  void la_deconnexion_ne_touche_pas_aux_autres_sessions() throws Exception {
    String email = "deconnexion.autre.session@exemple.fr";
    String premier = inscrireEtConnecter(email);
    String second = connecter(email);

    envoyer("POST", "/api/auth/deconnexion", null, premier);

    assertThat(get("/api/utilisateurs/moi", second).statusCode()).isEqualTo(200);
  }

  @Test
  void refuse_la_deconnexion_sans_jeton() throws Exception {
    HttpResponse<String> response = envoyer("POST", "/api/auth/deconnexion", null, null);

    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.body()).contains("Authentification requise");
  }

  @Test
  void le_changement_de_mot_de_passe_deconnecte_tous_les_appareils() throws Exception {
    String email = "changement@exemple.fr";
    String jeton = inscrireEtConnecter(email);
    String autreAppareil = connecter(email);

    HttpResponse<String> changement =
        changerMotDePasse(MOT_DE_PASSE, "nouveau-mot-de-passe", jeton);

    assertThat(changement.statusCode()).isEqualTo(204);
    assertThat(get("/api/utilisateurs/moi", jeton).statusCode()).isEqualTo(401);
    assertThat(get("/api/utilisateurs/moi", autreAppareil).statusCode()).isEqualTo(401);
  }

  @Test
  void le_nouveau_mot_de_passe_permet_de_se_connecter_et_l_ancien_est_refuse() throws Exception {
    String email = "nouveau.mot.de.passe@exemple.fr";
    String jeton = inscrireEtConnecter(email);
    changerMotDePasse(MOT_DE_PASSE, "nouveau-mot-de-passe", jeton);

    HttpResponse<String> avecAncien = connexion(email, "jeton");
    HttpResponse<String> avecNouveau = connexion(email, "nouveau-mot-de-passe");

    assertThat(avecAncien.statusCode()).isEqualTo(400);
    assertThat(avecNouveau.statusCode()).isEqualTo(200);
    assertThat(avecNouveau.body()).contains("\"jeton\"");
  }

  @Test
  void le_changement_de_mot_de_passe_ne_touche_pas_au_compte_d_un_autre() throws Exception {
    String emailAutre = "autre.compte@exemple.fr";
    String jetonAutre = inscrireEtConnecter(emailAutre);
    String monJeton = inscrireEtConnecter("mon.compte@exemple.fr");

    changerMotDePasse(MOT_DE_PASSE, "nouveau-mot-de-passe", monJeton);

    assertThat(get("/api/utilisateurs/moi", jetonAutre).statusCode()).isEqualTo(200);
    assertThat(connexion(emailAutre, MOT_DE_PASSE).statusCode()).isEqualTo(200);
    assertThat(connexion(emailAutre, "nouveau-mot-de-passe").statusCode()).isEqualTo(400);
  }

  @Test
  void refuse_le_changement_si_l_ancien_mot_de_passe_est_faux() throws Exception {
    String jeton = inscrireEtConnecter("ancien.faux@exemple.fr");

    HttpResponse<String> changement =
        changerMotDePasse("mauvais-mot-de-passe", "autre-mot-de-passe", jeton);

    assertThat(changement.statusCode()).isEqualTo(400);
    assertThat(changement.body()).contains("Ancien mot de passe incorrect");
    assertThat(get("/api/utilisateurs/moi", jeton).statusCode()).isEqualTo(200);
  }

  @Test
  void refuse_un_nouveau_mot_de_passe_hors_politique() throws Exception {
    String jeton = inscrireEtConnecter("politique@exemple.fr");

    HttpResponse<String> changement = changerMotDePasse(MOT_DE_PASSE, "court", jeton);

    assertThat(changement.statusCode()).isEqualTo(400);
    assertThat(get("/api/utilisateurs/moi", jeton).statusCode()).isEqualTo(200);
  }

  @Test
  void refuse_le_changement_sans_jeton() throws Exception {
    HttpResponse<String> changement = changerMotDePasse(MOT_DE_PASSE, "nouveau-mot-de-passe", null);

    assertThat(changement.statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> changerMotDePasse(String ancien, String nouveau, String jeton)
      throws Exception {
    return envoyer(
        "PUT",
        "/api/utilisateurs/moi/mot-de-passe",
        """
        {"ancienMotDePasse":"%s","nouveauMotDePasse":"%s"}
        """
            .formatted(ancien, nouveau),
        jeton);
  }

  private String inscrireEtConnecter(String email) throws Exception {
    String inscription =
        """
        {"email":"%s","motDePasse":"%s","nom":"Dupont","prenom":"Jean",
         "telephone":null,"role":"CLIENT"}
        """
            .formatted(email, MOT_DE_PASSE);
    HttpResponse<String> creation = envoyer("POST", "/api/auth/inscription", inscription, null);
    assertThat(creation.statusCode()).isEqualTo(201);
    return connecter(email);
  }

  private String connecter(String email) throws Exception {
    HttpResponse<String> connexion = connexion(email, MOT_DE_PASSE);
    assertThat(connexion.statusCode()).isEqualTo(200);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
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

  private HttpResponse<String> get(String chemin, String jeton) throws Exception {
    return envoyer("GET", chemin, null, jeton);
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
