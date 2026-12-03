package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** En-tetes de defense sur toutes les reponses, et origines limitees a la liste blanche. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class EntetesEtCorsIntegrationTest {

  private static final String ORIGINE_AUTORISEE = "https://fixio.test";
  private static final String AUTORISATION = "Access-Control-Allow-Origin";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void une_reponse_publique_et_un_refus_portent_les_memes_en_tetes_de_defense() throws Exception {
    verifierEntetes(appeler("GET", "/api/categories", null).headers());
    verifierEntetes(appeler("GET", "/api/utilisateurs/moi", null).headers());
  }

  @Test
  void une_origine_de_la_liste_blanche_est_acceptee_sans_partage_d_identifiants() throws Exception {
    HttpResponse<String> reponse = appeler("OPTIONS", "/api/categories", ORIGINE_AUTORISEE);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(reponse.headers().firstValue(AUTORISATION)).hasValue(ORIGINE_AUTORISEE);
    assertThat(reponse.headers().firstValue("Access-Control-Allow-Credentials")).isEmpty();
  }

  @Test
  void une_origine_inconnue_est_refusee() throws Exception {
    for (String origine : new String[] {"https://pirate.example", "https://fixio.test.pirate.fr"}) {
      for (String methode : new String[] {"OPTIONS", "GET"}) {
        HttpResponse<String> reponse = appeler(methode, "/api/categories", origine);

        assertThat(reponse.statusCode()).isEqualTo(403);
        assertThat(reponse.headers().firstValue(AUTORISATION)).isEmpty();
      }
    }
  }

  private static void verifierEntetes(HttpHeaders entetes) {
    assertThat(entetes.firstValue("Content-Security-Policy").orElseThrow())
        .startsWith("default-src 'self';")
        .contains("frame-ancestors 'none'")
        .doesNotContain("unsafe", "*");
    assertThat(entetes.firstValue("X-Content-Type-Options")).hasValue("nosniff");
    assertThat(entetes.firstValue("X-Frame-Options")).hasValue("DENY");
    assertThat(entetes.firstValue("Referrer-Policy")).hasValue("same-origin");
    assertThat(entetes.firstValue("Permissions-Policy").orElseThrow())
        .contains("geolocation=()", "camera=()", "microphone=()");
  }

  private HttpResponse<String> appeler(String methode, String chemin, String origine)
      throws Exception {
    HttpRequest.Builder requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
            .method(methode, HttpRequest.BodyPublishers.noBody());
    if (origine != null) {
      requete.header("Origin", origine).header("Access-Control-Request-Method", "GET");
    }
    return HttpClient.newHttpClient().send(requete.build(), HttpResponse.BodyHandlers.ofString());
  }
}
