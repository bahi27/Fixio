package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints des missions. */
@Configuration
public class DocumentationMissionConfiguration {

  private static final String JETON = "Jeton absent ou invalide";

  @Bean
  public OpenApiCustomizer documentationDeLAcceptation() {
    return openApi ->
        documenter(
            openApi,
            "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation",
            PathItem::getPost,
            "Accepter une offre : les autres sont refusees, la demande est attribuee et la mission"
                + " creee (role CLIENT)",
            Map.of(
                "200",
                    "Offre ACCEPTEE, demande ATTRIBUEE et mission PLANIFIEE, en une seule transaction",
                "400", "Offre expiree ou plus en attente, ou demande non publiee",
                "401", JETON,
                "403", "Role CLIENT requis",
                "404", "Demande ou offre introuvable (ou d'un autre client)",
                "409", "Une autre acceptation ou annulation est passee en meme temps"));
  }
}
