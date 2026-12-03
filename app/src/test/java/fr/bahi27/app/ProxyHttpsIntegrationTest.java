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
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Le proxy termine HTTPS et l'annonce par X-Forwarded-Proto : le navigateur recoit alors HSTS. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ProxyHttpsIntegrationTest {

  private static final String HSTS = "Strict-Transport-Security";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Test
  void hsts_est_envoye_derriere_un_proxy_https() throws Exception {
    assertThat(sante("https").headers().firstValue(HSTS))
        .hasValue("max-age=31536000 ; includeSubDomains");
  }

  @Test
  void hsts_n_est_pas_envoye_en_http_simple() throws Exception {
    assertThat(sante("http").headers().firstValue(HSTS)).isEmpty();
  }

  private HttpResponse<String> sante(String protocole) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/actuator/health"))
            .header("X-Forwarded-Proto", protocole)
            .header("X-Forwarded-For", "203.0.113.7")
            .build();
    return HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
