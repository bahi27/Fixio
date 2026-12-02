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

class DocumentationApiConfigurationTest {

  private final DocumentationApiConfiguration configuration = new DocumentationApiConfiguration();

  @Test
  void documenteLesEndpointsDUtilisateur() {
    OpenAPI openApi = openApiAvecLesOnzeEndpoints();

    configuration.documentationDesEndpoints().customise(openApi);

    verifier(
        openApi,
        "/api/auth/inscription",
        PathItem::getPost,
        "Creer un compte CLIENT ou ARTISAN",
        "201",
        "400");
    verifier(
        openApi,
        "/api/auth/connexion",
        PathItem::getPost,
        "Se connecter et obtenir un jeton",
        "200",
        "400");
    verifier(
        openApi, "/api/utilisateurs/moi", PathItem::getGet, "Consulter son profil", "200", "401");
    verifier(
        openApi,
        "/api/utilisateurs/moi",
        PathItem::getPut,
        "Modifier son profil",
        "200",
        "400",
        "401");
    verifier(
        openApi,
        "/api/utilisateurs/moi",
        PathItem::getDelete,
        "Desactiver son compte",
        "204",
        "401");
  }

  @Test
  void documenteLesEndpointsDesAdresses() {
    OpenAPI openApi = openApiAvecLesOnzeEndpoints();

    configuration.documentationDesAdresses().customise(openApi);

    verifier(
        openApi,
        "/api/utilisateurs/moi/adresses",
        PathItem::getGet,
        "Lister ses adresses",
        "200",
        "401");
    verifier(
        openApi,
        "/api/utilisateurs/moi/adresses",
        PathItem::getPost,
        "Ajouter une adresse",
        "201",
        "400",
        "401");
    verifier(
        openApi,
        "/api/utilisateurs/moi/adresses/{adresseId}/defaut",
        PathItem::getPut,
        "Definir une adresse par defaut",
        "200",
        "404",
        "401");
    verifier(
        openApi,
        "/api/utilisateurs/moi/adresses/{adresseId}",
        PathItem::getDelete,
        "Supprimer une adresse",
        "204",
        "400",
        "404",
        "401");
  }

  private static void verifier(
      OpenAPI openApi,
      String chemin,
      Function<PathItem, Operation> methode,
      String resume,
      String... codes) {
    Operation operation = methode.apply(openApi.getPaths().get(chemin));
    assertEquals(resume, operation.getSummary());
    for (String code : codes) {
      assertNotNull(operation.getResponses().get(code), "code " + code + " absent sur " + chemin);
    }
  }

  private static OpenAPI openApiAvecLesOnzeEndpoints() {
    Paths paths = new Paths();
    paths.addPathItem("/api/auth/inscription", new PathItem().post(operation()));
    paths.addPathItem("/api/auth/connexion", new PathItem().post(operation()));
    paths.addPathItem(
        "/api/utilisateurs/moi",
        new PathItem().get(operation()).put(operation()).delete(operation()));
    paths.addPathItem(
        "/api/utilisateurs/moi/adresses", new PathItem().get(operation()).post(operation()));
    paths.addPathItem(
        "/api/utilisateurs/moi/adresses/{adresseId}/defaut", new PathItem().put(operation()));
    paths.addPathItem(
        "/api/utilisateurs/moi/adresses/{adresseId}", new PathItem().delete(operation()));
    return new OpenAPI().paths(paths);
  }

  private static Operation operation() {
    return new Operation().responses(new ApiResponses());
  }
}
