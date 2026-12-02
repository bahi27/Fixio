package fr.bahi27.app.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class DocumentationRequestConfigurationTest {

  private static final String DEMANDES = "/api/clients/moi/demandes";
  private static final String DEMANDE = DEMANDES + "/{demandeId}";

  @Test
  void documenteLesDemandesDuClientAvecLeRoleEtLesCodes() {
    OpenAPI openApi = openApiAvecLesDemandes();

    new DocumentationRequestConfiguration().documentationDesDemandesClient().customise(openApi);

    verifier(openApi, DEMANDES, PathItem::getPost, "201", "400", "401", "403", "404");
    verifier(openApi, DEMANDES, PathItem::getGet, "200", "400", "401", "403");
    verifier(openApi, DEMANDE, PathItem::getGet, "200", "401", "403", "404");
    verifier(openApi, DEMANDE, PathItem::getPut, "200", "400", "401", "403", "404", "409");
    verifier(
        openApi, DEMANDE + "/publication", PathItem::getPost, "200", "400", "401", "403", "404");
    verifier(
        openApi, DEMANDE + "/annulation", PathItem::getPost, "200", "400", "401", "403", "404");
    assertEquals(
        "Creer une demande en brouillon (role CLIENT)",
        openApi.getPaths().get(DEMANDES).getPost().getSummary());
  }

  @Test
  void documenteLesPiecesJointesAvecLeRoleEtLesCodes() {
    String pieces = DEMANDE + "/pieces-jointes";
    String artisan = "/api/artisans/moi/demandes/{demandeId}/pieces-jointes/{pieceId}/contenu";
    Paths paths = new Paths();
    paths.addPathItem(pieces, new PathItem().get(operation()).post(operation()));
    paths.addPathItem(pieces + "/{pieceId}/contenu", new PathItem().get(operation()));
    paths.addPathItem(pieces + "/{pieceId}", new PathItem().delete(operation()));
    paths.addPathItem(artisan, new PathItem().get(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationRequestConfiguration().documentationDesPiecesJointes().customise(openApi);

    verifier(openApi, pieces, PathItem::getPost, "201", "400", "401", "403", "404", "413");
    verifier(openApi, pieces, PathItem::getGet, "200", "401", "403", "404");
    verifier(openApi, pieces + "/{pieceId}/contenu", PathItem::getGet, "200", "403", "404");
    verifier(openApi, pieces + "/{pieceId}", PathItem::getDelete, "204", "400", "403", "404");
    verifier(openApi, artisan, PathItem::getGet, "200", "401", "403", "404");
  }

  @Test
  void documenteLesDemandesVuesParLArtisan() {
    String demandes = "/api/artisans/moi/demandes";
    Paths paths = new Paths();
    paths.addPathItem(demandes, new PathItem().get(operation()));
    paths.addPathItem(demandes + "/{demandeId}", new PathItem().get(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationRequestConfiguration().documentationDesDemandesArtisan().customise(openApi);

    verifier(openApi, demandes, PathItem::getGet, "200", "400", "401", "403");
    verifier(openApi, demandes + "/{demandeId}", PathItem::getGet, "200", "401", "403", "404");
  }

  private static void verifier(
      OpenAPI openApi, String chemin, Function<PathItem, Operation> methode, String... codes) {
    Operation operation = methode.apply(openApi.getPaths().get(chemin));
    assertNotNull(operation.getSummary(), "resume absent sur " + chemin);
    for (String code : codes) {
      assertNotNull(operation.getResponses().get(code), "code " + code + " absent sur " + chemin);
    }
  }

  private static OpenAPI openApiAvecLesDemandes() {
    Paths paths = new Paths();
    paths.addPathItem(DEMANDES, new PathItem().get(operation()).post(operation()));
    paths.addPathItem(DEMANDE, new PathItem().get(operation()).put(operation()));
    paths.addPathItem(DEMANDE + "/publication", new PathItem().post(operation()));
    paths.addPathItem(DEMANDE + "/annulation", new PathItem().post(operation()));
    return new OpenAPI().paths(paths);
  }

  private static Operation operation() {
    return new Operation().responses(new ApiResponses());
  }
}
