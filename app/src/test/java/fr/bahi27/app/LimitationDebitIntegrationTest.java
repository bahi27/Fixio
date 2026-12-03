package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.Visiteurs;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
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

/** Limites du vrai lancement : 5 connexions/min/IP, 5 inscriptions/h/IP, 120 requetes/min. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class LimitationDebitIntegrationTest {

  private static final String CONNEXION =
      "{\"email\":\"inconnu@exemple.fr\",\"motDePasse\":\"faux\"}";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void la_sixieme_connexion_de_la_minute_est_refusee_pour_cette_adresse_seulement()
      throws Exception {
    String adresse = Visiteurs.nouvelleAdresse();
    for (int essai = 1; essai <= 5; essai++) {
      assertThat(poster("/api/auth/connexion", CONNEXION, adresse).statusCode()).isEqualTo(400);
    }

    verifierRefus(poster("/api/auth/connexion", CONNEXION, adresse), 60);
    assertThat(poster("/api/auth/connexion", CONNEXION, Visiteurs.nouvelleAdresse()).statusCode())
        .isEqualTo(400);
  }

  /** Un faux X-Forwarded-For ajoute par le client est a gauche de celui que le proxy ecrit. */
  @Test
  void falsifier_x_forwarded_for_ne_contourne_pas_la_limite() throws Exception {
    String adresse = Visiteurs.nouvelleAdresse();
    for (int essai = 1; essai <= 5; essai++) {
      poster("/api/auth/connexion", CONNEXION, "9.9.9." + essai + ", " + adresse);
    }

    verifierRefus(poster("/api/auth/connexion", CONNEXION, "9.9.9.9, " + adresse), 60);
  }

  @Test
  void la_sixieme_inscription_de_l_heure_est_refusee() throws Exception {
    String adresse = Visiteurs.nouvelleAdresse();
    for (int essai = 1; essai <= 5; essai++) {
      assertThat(poster("/api/auth/inscription", inscription(essai), adresse).statusCode())
          .isEqualTo(201);
    }

    verifierRefus(poster("/api/auth/inscription", inscription(6), adresse), 3600);
    assertThat(utilisateurRepository.trouverParEmail("debit6@exemple.fr")).isEmpty();
  }

  @Test
  void la_cent_vingt_et_unieme_requete_d_un_utilisateur_est_refusee_meme_s_il_change_d_adresse()
      throws Exception {
    ComptesDeTest comptes =
        new ComptesDeTest(new RequetesHttp(port), utilisateurRepository, passwordHasher);
    String jeton = comptes.inscrireEtConnecter("bavard@exemple.fr", "CLIENT");
    String autre = comptes.inscrireEtConnecter("calme@exemple.fr", "CLIENT");
    for (int requete = 1; requete <= 120; requete++) {
      assertThat(lireProfil(jeton).statusCode()).isEqualTo(200);
    }

    verifierRefus(lireProfil(jeton), 60);
    assertThat(lireProfil(autre).statusCode()).isEqualTo(200);
  }

  private static void verifierRefus(HttpResponse<String> reponse, int attenteMaximale) {
    assertThat(reponse.statusCode()).isEqualTo(429);
    assertThat(Integer.parseInt(reponse.headers().firstValue("Retry-After").orElseThrow()))
        .isBetween(1, attenteMaximale);
    assertThat(reponse.body()).contains("\"status\":429").contains("Trop de tentatives");
  }

  private static String inscription(int numero) {
    return """
        {"email":"debit%d@exemple.fr","motDePasse":"motdepasse-solide","nom":"Dupont",
         "prenom":"Jean","telephone":null,"role":"CLIENT"}
        """
        .formatted(numero);
  }

  private HttpResponse<String> lireProfil(String jeton) throws Exception {
    return new RequetesHttp(port).envoyer("GET", "/api/utilisateurs/moi", null, jeton);
  }

  private HttpResponse<String> poster(String chemin, String corps, String adresse)
      throws Exception {
    HttpRequest requete =
        Visiteurs.requeteDepuis(adresse, port, chemin)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(corps))
            .build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
