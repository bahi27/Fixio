package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints du module request. */
@Configuration
public class DocumentationRequestConfiguration {

  private static final String DEMANDES = "/api/clients/moi/demandes";
  private static final String DEMANDE = DEMANDES + "/{demandeId}";
  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_CLIENT = "Role CLIENT requis";
  private static final String INTROUVABLE = "Demande introuvable (ou d'un autre client)";

  @Bean
  public OpenApiCustomizer documentationDesDemandesClient() {
    return openApi -> {
      documenter(
          openApi,
          DEMANDES,
          PathItem::getPost,
          "Creer une demande en brouillon (role CLIENT)",
          Map.of(
              "201", "Demande creee en BROUILLON",
              "400", "Donnees invalides ou specialite inconnue",
              "401", JETON,
              "403", ROLE_CLIENT,
              "404", "Adresse introuvable (ou d'un autre utilisateur)"));
      documenter(
          openApi,
          DEMANDES,
          PathItem::getGet,
          "Lister ses demandes, les plus recentes d'abord (role CLIENT, pagine)",
          Map.of(
              "200",
              "Page de demandes",
              "400",
              "Pagination invalide (taille maximale 50)",
              "401",
              JETON,
              "403",
              ROLE_CLIENT));
      documenter(
          openApi,
          DEMANDE,
          PathItem::getGet,
          "Consulter une de ses demandes (role CLIENT)",
          Map.of(
              "200", "Detail de la demande", "401", JETON, "403", ROLE_CLIENT, "404", INTROUVABLE));
      documenter(
          openApi,
          DEMANDE,
          PathItem::getPut,
          "Modifier une demande en brouillon (role CLIENT)",
          Map.of(
              "200",
              "Demande modifiee",
              "400",
              "Donnees invalides ou demande qui n'est plus en brouillon",
              "401",
              JETON,
              "403",
              ROLE_CLIENT,
              "404",
              INTROUVABLE,
              "409",
              "Demande modifiee en meme temps par une autre operation"));
      documenterTransitions(openApi);
    };
  }

  private static void documenterTransitions(OpenAPI openApi) {
    documenter(
        openApi,
        DEMANDE + "/publication",
        PathItem::getPost,
        "Publier une demande en brouillon (role CLIENT)",
        Map.of(
            "200",
            "Demande PUBLIEE, visible des artisans de la specialite",
            "400",
            "Demande qui n'est pas en brouillon, date passee ou specialite inconnue",
            "401",
            JETON,
            "403",
            ROLE_CLIENT,
            "404",
            INTROUVABLE + " ou adresse supprimee",
            "409",
            "Demande modifiee en meme temps par une autre operation"));
    documenter(
        openApi,
        DEMANDE + "/annulation",
        PathItem::getPost,
        "Annuler une demande en brouillon ou publiee (role CLIENT)",
        Map.of(
            "200",
            "Demande ANNULEE, ses offres en attente passent a REFUSEE",
            "400",
            "Demande deja attribuee, terminee ou annulee",
            "401",
            JETON,
            "403",
            ROLE_CLIENT,
            "404",
            INTROUVABLE,
            "409",
            "Demande modifiee en meme temps par une autre operation"));
  }
}
