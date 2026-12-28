package fr.bahi27.app.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Map;
import java.util.function.Function;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Resume et codes de retour de chaque endpoint. Centralise ici car springdoc vit dans app et non
 * dans web.
 */
@Configuration
public class DocumentationApiConfiguration {

  @Bean
  public OpenApiCustomizer documentationDesEndpoints() {
    return openApi -> {
      documenter(
          openApi,
          "/api/auth/inscription",
          PathItem::getPost,
          "Creer un compte CLIENT ou ARTISAN",
          Map.of(
              "201",
              "Compte cree",
              "400",
              "Donnees invalides, email deja utilise ou artisan sans telephone"));
      documenter(
          openApi,
          "/api/auth/connexion",
          PathItem::getPost,
          "Se connecter et obtenir un jeton",
          Map.of("200", "Jeton delivre", "400", "Email ou mot de passe incorrect"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getGet,
          "Consulter son profil",
          Map.of("200", "Profil de l'utilisateur connecte", "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getPut,
          "Modifier son profil",
          Map.of(
              "200", "Profil modifie",
              "400", "Donnees invalides ou email deja utilise",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getDelete,
          "Desactiver son compte",
          Map.of(
              "204", "Compte desactive et jetons revoques",
              "401", "Jeton absent ou invalide"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDeLaSession() {
    return openApi -> {
      documenter(
          openApi,
          "/api/auth/session",
          PathItem::getGet,
          "Savoir qui est connecte (tous les roles)",
          Map.of("200", "Utilisateur connecte", "401", "Jeton ou cookie absent ou invalide"));
      documenter(
          openApi,
          "/api/csrf",
          PathItem::getGet,
          "Obtenir le jeton CSRF de la session du site, a renvoyer dans X-CSRF-Token",
          Map.of("200", "Jeton CSRF", "401", "Jeton ou cookie absent ou invalide"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesAdresses() {
    return openApi -> {
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses",
          PathItem::getGet,
          "Lister ses adresses",
          Map.of("200", "Adresses de l'utilisateur connecte", "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses",
          PathItem::getPost,
          "Ajouter une adresse",
          Map.of(
              "201", "Adresse creee",
              "400", "Donnees invalides",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses/{adresseId}/defaut",
          PathItem::getPut,
          "Definir une adresse par defaut",
          Map.of(
              "200", "Adresse par defaut mise a jour",
              "404", "Adresse introuvable (ou d'un autre utilisateur)",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses/{adresseId}",
          PathItem::getDelete,
          "Supprimer une adresse",
          Map.of(
              "204", "Adresse supprimee",
              "400", "Adresse par defaut a remplacer avant de la supprimer",
              "404", "Adresse introuvable (ou d'un autre utilisateur)",
              "401", "Jeton absent ou invalide"));
    };
  }

  /** Partage avec les autres classes de documentation du package. */
  static void documenter(
      OpenAPI openApi,
      String chemin,
      Function<PathItem, Operation> methode,
      String resume,
      Map<String, String> codes) {
    Operation operation = methode.apply(openApi.getPaths().get(chemin));
    operation.setSummary(resume);
    codes.forEach(
        (code, description) ->
            operation
                .getResponses()
                .addApiResponse(code, new ApiResponse().description(description)));
  }
}
