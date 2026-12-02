package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationOffreConfigurationTest.verifier;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;

class DocumentationMissionConfigurationTest {

  @Test
  void documenteLAcceptation() {
    String chemin = "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation";
    Paths paths = new Paths();
    paths.addPathItem(chemin, new PathItem().post(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationMissionConfiguration().documentationDeLAcceptation().customise(openApi);

    verifier(openApi, chemin, PathItem::getPost, "200", "400", "401", "403", "404", "409");
  }

  private static Operation operation() {
    return new Operation().responses(new ApiResponses());
  }
}
