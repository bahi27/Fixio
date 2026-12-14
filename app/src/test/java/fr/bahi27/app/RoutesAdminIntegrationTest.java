package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.InventaireRoutes;
import fr.bahi27.app.support.InventaireRoutes.Route;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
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
 * Chaque route d'administration, decouverte a l'execution, refuse un client et un artisan (403) :
 * une route ajoutee plus tard est couverte sans rien changer ici.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class RoutesAdminIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private ApplicationContext contexte;
  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void toutes_les_routes_d_administration_refusent_client_et_artisan() throws Exception {
    RequetesHttp requetes = new RequetesHttp(port);
    ComptesDeTest comptes = new ComptesDeTest(requetes, utilisateurRepository, passwordHasher);
    String client = comptes.inscrireEtConnecter("client.routes.admin@exemple.fr", "CLIENT");
    String artisan = comptes.inscrireEtConnecter("artisan.routes.admin@exemple.fr", "ARTISAN");
    List<Route> admin =
        InventaireRoutes.protegees(contexte).stream()
            .filter(route -> route.chemin().startsWith("/api/admin/"))
            .toList();
    List<String> ouvertes = new ArrayList<>();
    for (Route route : admin) {
      for (String jeton : List.of(client, artisan)) {
        int statut = requetes.envoyer(route.methode(), route.chemin(), "{}", jeton).statusCode();
        if (statut != 403) {
          ouvertes.add(route + " -> " + statut);
        }
      }
    }

    assertThat(admin).extracting(Route::chemin).contains("/api/admin/audit");
    assertThat(ouvertes).isEmpty();
  }
}
