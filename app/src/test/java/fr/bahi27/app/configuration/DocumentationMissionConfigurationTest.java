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

  @Test
  void documenteLesActions() {
    String artisan = "/api/artisans/moi/missions/{missionId}";
    String client = "/api/clients/moi/missions/{missionId}/annulation";
    Paths paths = new Paths();
    paths.addPathItem(artisan + "/planification", new PathItem().put(operation()));
    for (String action : new String[] {"/demarrage", "/fin", "/annulation"}) {
      paths.addPathItem(artisan + action, new PathItem().post(operation()));
    }
    paths.addPathItem(client, new PathItem().post(operation()));
    OpenAPI openApi = new OpenAPI().paths(paths);

    new DocumentationMissionConfiguration()
        .documentationDesActionsSurLesMissions()
        .customise(openApi);

    String[] codes = {"200", "400", "401", "403", "404", "409"};
    verifier(openApi, artisan + "/planification", PathItem::getPut, codes);
    for (String action : new String[] {"/demarrage", "/fin", "/annulation"}) {
      verifier(openApi, artisan + action, PathItem::getPost, codes);
    }
    verifier(openApi, client, PathItem::getPost, codes);
  }

  private static Operation operation() {
    return new Operation().responses(new ApiResponses());
  }
}
