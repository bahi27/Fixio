package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.security.RoutesPubliques;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;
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
  void touteRouteHorsListeBlancheRenvoie401SansJeton() throws Exception {
    List<String> routesProtegees = routesProtegees();
    assertThat(routesProtegees)
        .as("le test doit voir au moins les routes du module user")
        .contains("/api/utilisateurs/moi", "/api/utilisateurs/moi/adresses/1");
  }

  @Test
  void aucuneRouteProtegeeNeRepondSansJeton() throws Exception {
    List<String> echecs = new ArrayList<>();
    for (String[] route : routesAAppeler()) {
      int statut = appeler(route[0], route[1]);
      if (statut != 401) {
        echecs.add(route[0] + " " + route[1] + " -> " + statut);
      }
    }
    assertThat(echecs).as("routes non protegees (401 attendu, jeton absent)").isEmpty();
  }

  /** Couples (methode, chemin) a appeler : routes enregistrees moins la liste blanche. */
  private List<String[]> routesAAppeler() {
    List<String[]> routes = new ArrayList<>();
    for (RequestMappingInfo info : tousLesMappings()) {
      for (String motif : info.getPatternValues()) {
        if (RoutesPubliques.estPublique(motif, false)) {
          continue;
        }
        String chemin = concretiser(motif);
        if (chemin == null) {
          continue;
        }
        for (RequestMethod methode : methodes(info)) {
          routes.add(new String[] {methode.name(), chemin});
        }
      }
    }
    return routes;
  }

  /** Chemins protegees, dedoublonnes, pour verifier que le test voit bien nos routes. */
  private List<String> routesProtegees() {
    List<String> chemins = new ArrayList<>();
    for (String[] route : routesAAppeler()) {
      if (!chemins.contains(route[1])) {
        chemins.add(route[1]);
      }
    }
    return chemins;
  }

  /** Tous les mappings enregistres : controllers MVC et endpoints actuator. */
  private Iterable<RequestMappingInfo> tousLesMappings() {
    List<RequestMappingInfo> infos = new ArrayList<>();
    contexte
        .getBeansOfType(RequestMappingInfoHandlerMapping.class)
        .values()
        .forEach(mapping -> infos.addAll(mapping.getHandlerMethods().keySet()));
    return infos;
  }

  private static Set<RequestMethod> methodes(RequestMappingInfo info) {
    Set<RequestMethod> methodes = info.getMethodsCondition().getMethods();
    return methodes.isEmpty() ? Set.of(RequestMethod.GET) : methodes;
  }

  /** Remplace les variables de chemin par une valeur neutre. */
  private static String concretiser(String motif) {
    if (motif.isEmpty() || motif.contains("*")) {
      return null;
    }
    return motif.replaceAll("\\{[^}]*}", "1");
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
