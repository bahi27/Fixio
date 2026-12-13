package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des ecrans d'administration des comptes. */
@Configuration
public class DocumentationAdministrationConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_ADMIN = "Role ADMIN requis";
  private static final String UTILISATEURS = "/api/admin/utilisateurs";
  private static final String INTROUVABLE = "Utilisateur introuvable";

  @Bean
  public OpenApiCustomizer documentationDesComptes() {
    return openApi -> {
      documenterListe(openApi);
      documenterSuspension(openApi);
    };
  }

  private static void documenterListe(OpenAPI openApi) {
    documenter(
        openApi,
        UTILISATEURS,
        PathItem::getGet,
        "Lister les comptes, filtres par role, statut et email complet ; email masque (role"
            + " ADMIN, pagine)",
        Map.of(
            "200",
            "Comptes, les plus recents d'abord",
            "400",
            "Filtre invalide ou taille de page au-dela de 50",
            "401",
            JETON,
            "403",
            ROLE_ADMIN));
  }

  private static void documenterSuspension(OpenAPI openApi) {
    documenter(
        openApi,
        UTILISATEURS + "/{utilisateurId}/suspension",
        PathItem::getPost,
        "Suspendre un compte actif et revoquer toutes ses sessions ; motif facultatif, journalise"
            + " (role ADMIN)",
        Map.of(
            "200",
            "Compte suspendu",
            "400",
            "Compte administrateur, deja suspendu ou desactive, motif trop long",
            "401",
            JETON,
            "403",
            ROLE_ADMIN,
            "404",
            INTROUVABLE));
    documenter(
        openApi,
        UTILISATEURS + "/{utilisateurId}/reactivation",
        PathItem::getPost,
        "Reactiver un compte suspendu (role ADMIN)",
        Map.of(
            "200",
            "Compte actif",
            "400",
            "Compte non suspendu",
            "401",
            JETON,
            "403",
            ROLE_ADMIN,
            "404",
            INTROUVABLE));
  }
}
