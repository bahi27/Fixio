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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AdresseIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final Pattern ID_ADRESSE = Pattern.compile("\"id\":(\\d+)");
  private static final String UNE_ADRESSE =
      """
      {"rue":"1 rue des Lilas","codePostal":"75001","ville":"Paris","pays":"France",
       "parDefaut":false}
      """;

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void ajoute_une_adresse_et_la_relit() throws Exception {
    String jeton = inscrireEtConnecter("adresse.ajout@exemple.fr");

    HttpResponse<String> creation =
        envoyer("POST", "/api/utilisateurs/moi/adresses", UNE_ADRESSE, jeton);
    HttpResponse<String> liste = envoyer("GET", "/api/utilisateurs/moi/adresses", null, jeton);

    assertThat(creation.statusCode()).isEqualTo(201);
    assertThat(liste.statusCode()).isEqualTo(200);
    assertThat(liste.body()).contains("1 rue des Lilas").contains("Paris");
  }

  @Test
  void la_premiere_adresse_devient_par_defaut() throws Exception {
    String jeton = inscrireEtConnecter("adresse.defaut@exemple.fr");

    HttpResponse<String> creation =
        envoyer("POST", "/api/utilisateurs/moi/adresses", UNE_ADRESSE, jeton);

    assertThat(creation.body()).contains("\"parDefaut\":true");
  }

  @Test
  void une_seule_adresse_reste_par_defaut() throws Exception {
    String jeton = inscrireEtConnecter("adresse.unique@exemple.fr");
    envoyer("POST", "/api/utilisateurs/moi/adresses", UNE_ADRESSE, jeton);
    String secondeId = creerAdresse(jeton, "2 rue des Roses", "69001", "Lyon");

    HttpResponse<String> changement =
        envoyer("PUT", "/api/utilisateurs/moi/adresses/" + secondeId + "/defaut", null, jeton);
    HttpResponse<String> liste = envoyer("GET", "/api/utilisateurs/moi/adresses", null, jeton);

    assertThat(changement.statusCode()).isEqualTo(200);
    assertThat(liste.body()).contains("\"ville\":\"Lyon\"");
    assertThat(occurrences(liste.body(), "\"parDefaut\":true")).isEqualTo(1);
  }

  @Test
  void supprime_une_adresse() throws Exception {
    String jeton = inscrireEtConnecter("adresse.suppression@exemple.fr");
    String adresseId = creerAdresse(jeton, "3 rue des Pins", "33000", "Bordeaux");

    HttpResponse<String> suppression =
        envoyer("DELETE", "/api/utilisateurs/moi/adresses/" + adresseId, null, jeton);
    HttpResponse<String> liste = envoyer("GET", "/api/utilisateurs/moi/adresses", null, jeton);

    assertThat(suppression.statusCode()).isEqualTo(204);
    assertThat(liste.body()).doesNotContain("3 rue des Pins");
  }

  @Test
  void une_adresse_supprimee_est_introuvable_ensuite() throws Exception {
    String jeton = inscrireEtConnecter("adresse.deux.fois@exemple.fr");
    String chemin =
        "/api/utilisateurs/moi/adresses/" + creerAdresse(jeton, "4 rue Haute", "33000", "Bordeaux");
    assertThat(envoyer("DELETE", chemin, null, jeton).statusCode()).isEqualTo(204);

    assertThat(envoyer("DELETE", chemin, null, jeton).statusCode()).isEqualTo(404);
    assertThat(envoyer("PUT", chemin + "/defaut", null, jeton).statusCode()).isEqualTo(404);
  }

  @Test
  void refuse_une_adresse_invalide() throws Exception {
    String jeton = inscrireEtConnecter("adresse.invalide@exemple.fr");

    HttpResponse<String> response =
        envoyer(
            "POST",
            "/api/utilisateurs/moi/adresses",
            """
            {"rue":"","codePostal":"75001","ville":"Paris","pays":"France","parDefaut":false}
            """,
            jeton);

    assertThat(response.statusCode()).isEqualTo(400);
    assertThat(response.body()).contains("validationErrors").contains("rue");
  }

  @Test
  void ne_peut_pas_toucher_l_adresse_d_un_autre() throws Exception {
    String jetonAutre = inscrireEtConnecter("adresse.victime@exemple.fr");
    String adresseDeLAutre = creerAdresse(jetonAutre, "9 rue privee", "13001", "Marseille");
    String monJeton = inscrireEtConnecter("adresse.intrus@exemple.fr");

    HttpResponse<String> changement =
        envoyer(
            "PUT", "/api/utilisateurs/moi/adresses/" + adresseDeLAutre + "/defaut", null, monJeton);
    HttpResponse<String> suppression =
        envoyer("DELETE", "/api/utilisateurs/moi/adresses/" + adresseDeLAutre, null, monJeton);

    assertThat(changement.statusCode()).isEqualTo(404);
    assertThat(changement.body()).contains("Adresse introuvable");
    assertThat(suppression.statusCode()).isEqualTo(404);
    assertThat(envoyer("GET", "/api/utilisateurs/moi/adresses", null, jetonAutre).body())
        .contains("9 rue privee");
  }

  @Test
  void refuse_tous_les_endpoints_sans_jeton() throws Exception {
    assertThat(envoyer("GET", "/api/utilisateurs/moi/adresses", null, null).statusCode())
        .isEqualTo(401);
    assertThat(envoyer("POST", "/api/utilisateurs/moi/adresses", UNE_ADRESSE, null).statusCode())
        .isEqualTo(401);
    assertThat(envoyer("PUT", "/api/utilisateurs/moi/adresses/1/defaut", null, null).statusCode())
        .isEqualTo(401);
    assertThat(envoyer("DELETE", "/api/utilisateurs/moi/adresses/1", null, null).statusCode())
        .isEqualTo(401);
  }

  private String creerAdresse(String jeton, String rue, String codePostal, String ville)
      throws Exception {
    String corps =
        """
        {"rue":"%s","codePostal":"%s","ville":"%s","pays":"France","parDefaut":false}
        """
            .formatted(rue, codePostal, ville);
    HttpResponse<String> creation = envoyer("POST", "/api/utilisateurs/moi/adresses", corps, jeton);
    assertThat(creation.statusCode()).isEqualTo(201);
    Matcher matcher = ID_ADRESSE.matcher(creation.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }

  private int occurrences(String texte, String motif) {
    int total = 0;
    int position = texte.indexOf(motif);
    while (position >= 0) {
      total++;
      position = texte.indexOf(motif, position + motif.length());
    }
    return total;
  }

  private String inscrireEtConnecter(String email) throws Exception {
    String inscription =
        """
        {"email":"%s","motDePasse":"motdepasse-solide","nom":"Dupont","prenom":"Jean",
         "telephone":null,"role":"CLIENT"}
        """
            .formatted(email);
    assertThat(envoyer("POST", "/api/auth/inscription", inscription, null).statusCode())
        .isEqualTo(201);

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
