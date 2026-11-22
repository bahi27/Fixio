package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.InventaireRoutes;
import fr.bahi27.app.support.InventaireRoutes.Route;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Refus par defaut : toute route enregistree exige un jeton, sauf la liste blanche.
 *
 * <p>Le test parcourt les routes reellement enregistrees (controllers et actuator). Ajouter un
 * endpoint sans le proteger fait donc echouer ce test, sans qu'on ait a le mettre a jour.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ToutesLesRoutesSontProtegeesIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private ApplicationContext contexte;

  @Test
  void l_inventaire_voit_bien_les_routes_du_module_user() {
    assertThat(InventaireRoutes.cheminsProteges(contexte))
        .as("le test doit voir au moins les routes du module user")
        .contains("/api/utilisateurs/moi", "/api/utilisateurs/moi/adresses/1");
  }

  @Test
  void aucune_route_protegee_ne_repond_sans_jeton() throws Exception {
    List<String> echecs = new ArrayList<>();
    for (Route route : InventaireRoutes.protegees(contexte)) {
      int statut = appeler(route.methode(), route.chemin());
      if (statut != 401) {
        echecs.add(route.methode() + " " + route.chemin() + " -> " + statut);
      }
    }
    assertThat(echecs).as("routes non protegees (401 attendu, jeton absent)").isEmpty();
  }

  private int appeler(String methode, String chemin) throws Exception {
    HttpRequest requete =
        HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:" + port + chemin))
            .method(methode, HttpRequest.BodyPublishers.ofString("{}"))
            .header("Content-Type", "application/json")
            .build();
    HttpResponse<String> reponse =
        HttpClient.newHttpClient().send(requete, HttpResponse.BodyHandlers.ofString());
    return reponse.statusCode();
  }
}
