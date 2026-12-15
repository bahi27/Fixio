package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints des versements aux artisans. */
@Configuration
public class DocumentationVersementConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ARTISAN = "Role ARTISAN requis";
  private static final String ADMIN = "Role ADMIN requis";
  private static final String COMPTE = "/api/artisans/moi/compte-versement";
  private static final String PAGINATION = "Pagination ou filtre invalide (taille maximale 50)";
  private static final String PRESTATAIRE = "Prestataire de paiement indisponible, rien n'a change";

  @Bean
  public OpenApiCustomizer documentationDesVersementsDeLArtisan() {
    return openApi -> {
      documenter(
          openApi,
          COMPTE,
          PathItem::getGet,
          "Etat de son compte de versement, null avant la demande (role ARTISAN)",
          Map.of("200", "Etat du compte ou null", "401", JETON, "403", ARTISAN));
      documenter(
          openApi,
          COMPTE,
          PathItem::getPost,
          "Recevoir ses paiements : cree le compte Express au besoin et rend le lien d'inscription",
          Map.of(
              "201", "Lien d'inscription chez le prestataire, a usage unique",
              "400", "Paiement en ligne inactif",
              "401", JETON,
              "403", "Role ARTISAN et profil verifie requis",
              "503", PRESTATAIRE));
      documenter(
          openApi,
          COMPTE + "/actualisation",
          PathItem::getPost,
          "Relire l'etat de son compte chez le prestataire, au retour de l'inscription",
          Map.of(
              "200", "Etat du compte ou null",
              "401", JETON,
              "403", ARTISAN,
              "503", PRESTATAIRE));
      documenter(
          openApi,
          "/api/artisans/moi/versements",
          PathItem::getGet,
          "Lister ses versements : brut, commission, net et statut (role ARTISAN, pagine)",
          Map.of("200", "Page de versements", "400", PAGINATION, "401", JETON, "403", ARTISAN));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesVersementsAdministration() {
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/comptes-versement",
          PathItem::getGet,
          "Lister les comptes de versement des artisans, filtres par etat (role ADMIN)",
          Map.of("200", "Page de comptes", "400", PAGINATION, "401", JETON, "403", ADMIN));
      documenter(
          openApi,
          "/api/admin/versements",
          PathItem::getGet,
          "Lister les versements, filtres par statut, echecs compris (role ADMIN)",
          Map.of("200", "Page de versements", "400", PAGINATION, "401", JETON, "403", ADMIN));
      documenter(
          openApi,
          "/api/admin/versements/{versementId}/relance",
          PathItem::getPost,
          "Relancer un versement tout de suite ; journalise (role ADMIN)",
          Map.of(
              "200", "Versement apres la tentative",
              "400", "Versement deja fait ou annule",
              "401", JETON,
              "403", ADMIN,
              "404", "Versement introuvable"));
      documenter(
          openApi,
          "/api/admin/versements/{versementId}/annulation",
          PathItem::getPost,
          "Annuler chez le prestataire un versement deja fait ; journalise (role ADMIN)",
          Map.of(
              "200",
              "Versement annule",
              "400",
              "Versement pas fait",
              "401",
              JETON,
              "403",
              ADMIN,
              "404",
              "Versement introuvable",
              "503",
              PRESTATAIRE));
    };
  }
}
