package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Resume, codes de retour et role requis des ecrans d'administration : comptes, demandes, offres et
 * missions.
 */
@Configuration
public class DocumentationAdministrationConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_ADMIN = "Role ADMIN requis";
  private static final String UTILISATEURS = "/api/admin/utilisateurs";
  private static final String INTROUVABLE = "Utilisateur introuvable";
  private static final String FILTRE = "Filtre invalide ou taille de page au-dela de 50";
  private static final String DEMANDES = "/api/admin/demandes/{demandeId}";

  @Bean
  public OpenApiCustomizer documentationDeLaModeration() {
    return openApi -> {
      documenterListes(openApi);
      documenterMasquage(openApi);
      documenterAnnulation(openApi);
    };
  }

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

  private static void documenterListes(OpenAPI openApi) {
    Map<String, String> codes =
        Map.of("200", "Page", "400", FILTRE, "401", JETON, "403", ROLE_ADMIN);
    documenter(
        openApi,
        "/api/admin/demandes",
        PathItem::getGet,
        "Lister les demandes, filtrees par statut, specialite, client et masquage (role ADMIN,"
            + " pagine)",
        codes);
    documenter(
        openApi,
        "/api/admin/offres",
        PathItem::getGet,
        "Lister les offres, filtrees par statut, demande et artisan (role ADMIN, pagine)",
        codes);
    documenter(
        openApi,
        "/api/admin/missions",
        PathItem::getGet,
        "Lister les missions, filtrees par statut et offre (role ADMIN, pagine)",
        codes);
  }

  private static void documenterMasquage(OpenAPI openApi) {
    documenter(
        openApi,
        DEMANDES + "/masquage",
        PathItem::getPost,
        "Masquer une demande publiee : les artisans ne la voient plus ; motif facultatif,"
            + " journalise (role ADMIN)",
        Map.of(
            "200", "Demande masquee",
            "400", "Demande non publiee, deja masquee ou motif trop long",
            "401", JETON,
            "403", ROLE_ADMIN,
            "404", "Demande introuvable"));
    documenter(
        openApi,
        DEMANDES + "/demasquage",
        PathItem::getPost,
        "Rendre une demande masquee aux artisans (role ADMIN)",
        Map.of(
            "200", "Demande visible",
            "400", "Demande non masquee",
            "401", JETON,
            "403", ROLE_ADMIN,
            "404", "Demande introuvable"));
  }

  private static void documenterAnnulation(OpenAPI openApi) {
    documenter(
        openApi,
        "/api/admin/missions/{missionId}/annulation",
        PathItem::getPost,
        "Annuler une mission planifiee ou en cours avec un motif lu par les deux participants"
            + " (role ADMIN)",
        Map.of(
            "200", "Mission annulee, demande annulee",
            "400", "Motif absent, de moins de 5 ou de plus de 500 caracteres, ou mission finie",
            "401", JETON,
            "403", ROLE_ADMIN,
            "404", "Mission introuvable"));
  }
}
