package fr.bahi27.app.configuration;

import fr.bahi27.app.security.RoutesPubliques;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

  private static final String NOM_JETON = "jeton";

  private static final String DESCRIPTION_API =
      "Authentification : appeler POST /api/auth/connexion, copier le champ \"jeton\" de la reponse"
          + " puis cliquer sur Authorize et coller ce jeton."
          + " En-tete envoye : Authorization: Bearer <jeton>."
          + " Le jeton est opaque (pas un JWT), valable 24 h ; la deconnexion le revoque.";

  private static final String DESCRIPTION_JETON =
      "Jeton opaque renvoye par POST /api/auth/connexion (32 octets en Base64 URL, valable 24 h)."
          + " Coller uniquement le jeton : Swagger ajoute le prefixe \"Bearer \".";

  @Bean
  public OpenAPI bahi27OpenApi(
      @Value("${info.app.title}") String title, @Value("${info.app.version}") String version) {
    return new OpenAPI()
        .info(new Info().title(title).version(version).description(DESCRIPTION_API))
        .components(
            new Components()
                .addSecuritySchemes(
                    NOM_JETON,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .description(DESCRIPTION_JETON)));
  }

  /**
   * Sans cette exigence, Swagger garde le jeton saisi dans Authorize mais ne l'envoie jamais. Elle
   * suit la liste blanche de la securite : une nouvelle route protegee est couverte d'office.
   */
  @Bean
  public OpenApiCustomizer jetonExigeParLesRoutesProtegees() {
    return openApi ->
        openApi
            .getPaths()
            .forEach(
                (chemin, route) -> {
                  if (!RoutesPubliques.estPublique(chemin, true)) {
                    route
                        .readOperations()
                        .forEach(
                            operation ->
                                operation.addSecurityItem(
                                    new SecurityRequirement().addList(NOM_JETON)));
                  }
                });
  }

  /** Toute route de l'API peut repondre 429 : la limite est posee avant les controllers. */
  @Bean
  public OpenApiCustomizer documentationDesLimites() {
    return openApi ->
        openApi.getPaths().values().stream()
            .flatMap(route -> route.readOperations().stream())
            .forEach(
                operation ->
                    operation
                        .getResponses()
                        .addApiResponse(
                            "429",
                            new ApiResponse()
                                .description(
                                    "Trop de requetes ou quota atteint : attendre la duree de"
                                        + " l'en-tete Retry-After")));
  }
}
