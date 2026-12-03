package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.endpoint.web.WebEndpointsSupplier;
import org.springframework.boot.health.actuate.endpoint.HealthDescriptor;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class HealthEndpointIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @Autowired private HealthEndpoint healthEndpoint;

  @Autowired private WebEndpointsSupplier endpoints;

  @LocalServerPort private int port;

  @Test
  void actuatorHealthEndpointRenvoieStatusUp() {
    HealthDescriptor health = healthEndpoint.health();
    assertThat(health.getStatus().getCode()).isEqualTo("UP");
  }

  @Test
  void healthEstAccessibleEnHttpEtEnvNonExpose() throws Exception {
    HttpClient client = HttpClient.newHttpClient();

    HttpResponse<String> sante =
        client.send(requete("/actuator/health"), HttpResponse.BodyHandlers.ofString());
    HttpResponse<String> environnement =
        client.send(requete("/actuator/env"), HttpResponse.BodyHandlers.ofString());

    assertThat(sante.statusCode()).isEqualTo(200);
    assertThat(sante.body()).contains("\"status\":\"UP\"");
    // Non expose par actuator et non liste en route publique : refus par defaut.
    assertThat(environnement.statusCode()).isIn(401, 404);
    assertThat(environnement.body()).doesNotContain("propertySources");
  }

  @Test
  void health_est_le_seul_point_d_actuator_expose() {
    assertThat(endpoints.getEndpoints())
        .extracting(point -> point.getEndpointId().toString())
        .containsExactly("health");
  }

  private HttpRequest requete(String chemin) {
    return HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:" + port + chemin))
        .GET()
        .build();
  }
}
