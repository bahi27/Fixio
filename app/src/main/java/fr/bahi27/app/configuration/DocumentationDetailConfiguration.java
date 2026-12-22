package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Lectures par identifiant qui alimentent les pages de detail du site. */
@Configuration
public class DocumentationDetailConfiguration {

  @Bean
  public OpenApiCustomizer documentationDesDetails() {
    return openApi -> {
      detail(
          openApi,
          "/api/clients/moi/demandes/{demandeId}/offres/{offreId}",
          "Lire une offre recue, artisan en champs publics (role CLIENT)",
          "Demande ou offre introuvable (ou d'un autre client)");
      detail(
          openApi,
          "/api/artisans/moi/offres/{offreId}",
          "Lire une de ses offres (role ARTISAN)",
          "Offre introuvable (ou d'un autre artisan)");
      detail(
          openApi,
          "/api/artisans/moi/versements/{missionId}",
          "Lire le versement d'une de ses missions (role ARTISAN)",
          "Aucun versement, ou mission d'un autre artisan");
      detail(
          openApi,
          "/api/admin/artisans/{profilId}",
          "Lire un profil artisan a verifier ou deja traite (role ADMIN)",
          "Profil artisan introuvable");
      detail(
          openApi,
          "/api/admin/utilisateurs/{utilisateurId}",
          "Lire un compte, email masque (role ADMIN)",
          "Utilisateur introuvable");
      detail(
          openApi,
          "/api/admin/paiements/{paiementId}",
          "Lire un paiement (role ADMIN)",
          "Paiement introuvable");
    };
  }

  private static void detail(OpenAPI openApi, String chemin, String resume, String introuvable) {
    documenter(
        openApi,
        chemin,
        PathItem::getGet,
        resume,
        Map.of(
            "200",
            "Element demande",
            "401",
            "Jeton absent ou invalide",
            "403",
            "Autre role requis",
            "404",
            introuvable));
  }
}
