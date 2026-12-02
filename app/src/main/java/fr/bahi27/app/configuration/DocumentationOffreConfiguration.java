package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints des offres. */
@Configuration
public class DocumentationOffreConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_ARTISAN = "Role ARTISAN requis";
  private static final String OFFRES_ARTISAN = "/api/artisans/moi/offres";
  private static final String OFFRE_INTROUVABLE = "Offre introuvable (ou d'un autre artisan)";

  @Bean
  public OpenApiCustomizer documentationDesOffresArtisan() {
    return openApi -> {
      documenter(
          openApi,
          "/api/artisans/moi/demandes/{demandeId}/offres",
          PathItem::getPost,
          "Proposer une offre sur une demande publiee de sa specialite (role ARTISAN, verifie)",
          Map.of(
              "201", "Offre EN_ATTENTE",
              "400", "Donnees invalides, demande non publiee ou offre deja faite",
              "401", JETON,
              "403", "Role ARTISAN et profil verifie requis",
              "404", "Demande introuvable ou hors de portee de l'artisan"));
      documenter(
          openApi,
          OFFRES_ARTISAN,
          PathItem::getGet,
          "Lister ses offres, les plus recentes d'abord (role ARTISAN, pagine)",
          Map.of(
              "200",
              "Page d'offres",
              "400",
              "Pagination invalide (taille maximale 50)",
              "401",
              JETON,
              "403",
              ROLE_ARTISAN));
      documenter(
          openApi,
          OFFRES_ARTISAN + "/{offreId}",
          PathItem::getPut,
          "Modifier son offre tant qu'elle est EN_ATTENTE (role ARTISAN, verifie)",
          Map.of(
              "200", "Offre modifiee",
              "400", "Donnees invalides ou offre qui n'est plus en attente",
              "401", JETON,
              "403", "Role ARTISAN et profil verifie requis",
              "404", OFFRE_INTROUVABLE,
              "409", "Offre modifiee en meme temps par une autre operation"));
      documenter(
          openApi,
          OFFRES_ARTISAN + "/{offreId}/retrait",
          PathItem::getPost,
          "Retirer son offre ; elle ne pourra pas etre refaite (role ARTISAN)",
          Map.of(
              "200",
              "Offre RETIREE",
              "400",
              "Offre qui n'est plus en attente",
              "401",
              JETON,
              "403",
              ROLE_ARTISAN,
              "404",
              OFFRE_INTROUVABLE,
              "409",
              "Offre modifiee en meme temps par une autre operation"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesOffresRecues() {
    return openApi ->
        documenter(
            openApi,
            "/api/clients/moi/demandes/{demandeId}/offres",
            PathItem::getGet,
            "Lister les offres recues sur sa demande, artisan en champs publics (role CLIENT,"
                + " pagine)",
            Map.of(
                "200",
                    "Page d'offres : nom d'affichage, note, tarif indicatif et ville de l'artisan",
                "400", "Pagination invalide (taille maximale 50)",
                "401", JETON,
                "403", "Role CLIENT requis",
                "404", "Demande introuvable (ou d'un autre client)"));
  }

  @Bean
  public OpenApiCustomizer documentationDeLAcceptation() {
    return openApi ->
        documenter(
            openApi,
            "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation",
            PathItem::getPost,
            "Accepter une offre : les autres sont refusees, la demande est attribuee (role CLIENT)",
            Map.of(
                "200", "Offre ACCEPTEE et demande ATTRIBUEE, dans une seule transaction",
                "400", "Offre expiree ou plus en attente, ou demande non publiee",
                "401", JETON,
                "403", "Role CLIENT requis",
                "404", "Demande ou offre introuvable (ou d'un autre client)",
                "409", "Une autre acceptation ou annulation est passee en meme temps"));
  }
}
