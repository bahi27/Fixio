package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** En production la documentation est coupee (springdoc desactive) et hors liste blanche. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("prod")
@Testcontainers
class SwaggerDesactiveEnProductionIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void api_docs_non_servie() throws Exception {
    assertThat(obtenir("/v3/api-docs").statusCode()).isIn(401, 404);
  }

  @Test
  void swagger_ui_non_servi() throws Exception {
    assertThat(obtenir("/swagger-ui/index.html").statusCode()).isIn(401, 404);
    assertThat(obtenir("/swagger-ui.html").statusCode()).isIn(401, 404);
    assertThat(obtenir("/swagger-ui/swagger-initializer.js").statusCode()).isIn(401, 404);
  }

  @Test
  void aucune_description_openapi_n_est_exposee() throws Exception {
    HttpResponse<String> reponse = obtenir("/v3/api-docs");

    assertThat(reponse.body()).doesNotContain("\"openapi\"").doesNotContain("bahi27 API");
  }

  private HttpResponse<String> obtenir(String chemin) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder().uri(URI.create("http://localhost:" + port + chemin)).GET().build();
    return HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
        .send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
