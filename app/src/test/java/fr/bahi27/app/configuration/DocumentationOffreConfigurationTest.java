package fr.bahi27.app.configuration;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class DocumentationOffreConfigurationTest {

  private static final String OFFRES = "/api/artisans/moi/offres";
  private static final String PROPOSITION = "/api/artisans/moi/demandes/{demandeId}/offres";

  @Test
  void documenteLesOffresDeLArtisanAvecLeRoleEtLesCodes() {
    Paths paths = new Paths();
    paths.addPathItem(PROPOSITION, new PathItem().post(operation()));
    paths.addPathItem(OFFRES, new PathItem().get(operation()));
    paths.addPathItem(OFFRES + "/{offreId}", new PathItem().put(operation()));
    paths.addPathItem(OFFRES + "/{offreId}/retrait", new PathItem().post(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationOffreConfiguration().documentationDesOffresArtisan().customise(openApi);

    verifier(openApi, PROPOSITION, PathItem::getPost, "201", "400", "401", "403", "404");
    verifier(openApi, OFFRES, PathItem::getGet, "200", "400", "401", "403");
    verifier(openApi, OFFRES + "/{offreId}", PathItem::getPut, "200", "400", "403", "404", "409");
    verifier(openApi, OFFRES + "/{offreId}/retrait", PathItem::getPost, "200", "403", "404");
  }

  @Test
  void documenteLesOffresRecuesParLeClient() {
    String chemin = "/api/clients/moi/demandes/{demandeId}/offres";
    Paths paths = new Paths();
    paths.addPathItem(chemin, new PathItem().get(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationOffreConfiguration().documentationDesOffresRecues().customise(openApi);

    verifier(openApi, chemin, PathItem::getGet, "200", "400", "401", "403", "404");
  }

  @Test
  void documenteLAcceptation() {
    String chemin = "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation";
    Paths paths = new Paths();
    paths.addPathItem(chemin, new PathItem().post(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationOffreConfiguration().documentationDeLAcceptation().customise(openApi);

    verifier(openApi, chemin, PathItem::getPost, "200", "400", "401", "403", "404", "409");
  }

  static void verifier(
      OpenAPI openApi, String chemin, Function<PathItem, Operation> methode, String... codes) {
    Operation operation = methode.apply(openApi.getPaths().get(chemin));
    assertNotNull(operation.getSummary(), "resume absent sur " + chemin);
    for (String code : codes) {
      assertNotNull(operation.getResponses().get(code), "code " + code + " absent sur " + chemin);
    }
  }

  static Operation operation() {
    return new Operation().responses(new ApiResponses());
  }
}
