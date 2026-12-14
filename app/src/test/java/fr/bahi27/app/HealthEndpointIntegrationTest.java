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

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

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
  void seuls_health_et_metrics_sont_exposes() {
    assertThat(endpoints.getEndpoints())
        .extracting(point -> point.getEndpointId().toString())
        .containsExactlyInAnyOrder("health", "metrics");
  }

  @Test
  void la_preparation_depend_de_la_base_et_ne_montre_aucun_detail() throws Exception {
    HttpResponse<String> pret =
        HttpClient.newHttpClient()
            .send(requete("/actuator/health/readiness"), HttpResponse.BodyHandlers.ofString());

    assertThat(pret.statusCode()).isEqualTo(200);
    assertThat(pret.body()).contains("\"status\":\"UP\"").doesNotContain("postgres", "jdbc");
  }

  @Test
  void les_metriques_sont_reservees_a_l_administrateur() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    String client = comptes.inscrireEtConnecter("metriques.client@exemple.fr", "CLIENT");
    String admin = comptes.connecterAdministrateur("metriques.admin@exemple.fr");

    assertThat(requetes.envoyer("GET", "/actuator/metrics", null, null).statusCode())
        .isEqualTo(401);
    assertThat(requetes.envoyer("GET", "/actuator/metrics", null, client).statusCode())
        .isEqualTo(403);
    HttpResponse<String> liste = requetes.envoyer("GET", "/actuator/metrics", null, admin);
    assertThat(liste.statusCode()).isEqualTo(200);
    assertThat(liste.body()).contains("http.server.requests", "jvm.memory.used");
    HttpResponse<String> memoire =
        requetes.envoyer("GET", "/actuator/metrics/jvm.memory.used", null, admin);
    assertThat(memoire.body()).contains("\"name\":\"jvm.memory.used\"");
  }

  private HttpRequest requete(String chemin) {
    return Visiteurs.requete(port, chemin).GET().build();
  }
}
