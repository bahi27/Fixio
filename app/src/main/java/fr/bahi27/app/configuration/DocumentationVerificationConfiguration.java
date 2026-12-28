package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des documents de verification et du journal. */
@Configuration
public class DocumentationVerificationConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_ADMIN = "Role ADMIN requis";
  private static final String ROLE_ARTISAN = "Role ARTISAN requis";
  private static final String DOCUMENTS = "/api/artisans/moi/profil/documents";
  private static final String ADMIN_DOCUMENTS = "/api/admin/artisans/{profilId}/documents";

  @Bean
  public OpenApiCustomizer documentationDesDocumentsDeVerification() {
    return openApi -> {
      documenterArtisan(openApi);
      documenterAdministrateur(openApi);
    };
  }

  @Bean
  public OpenApiCustomizer documentationDuJournalDAudit() {
    return openApi ->
        documenter(
            openApi,
            "/api/admin/audit",
            PathItem::getGet,
            "Consulter le journal d'audit, filtre par action, acteur, cible et periode (role"
                + " ADMIN, pagine)",
            Map.of(
                "200",
                "Evenements, les plus recents d'abord",
                "400",
                "Filtre invalide, periode inversee ou taille de page au-dela de 50",
                "401",
                JETON,
                "403",
                ROLE_ADMIN));
  }

  private static void documenterArtisan(OpenAPI openApi) {
    documenter(
        openApi,
        DOCUMENTS,
        PathItem::getPost,
        "Envoyer un document de verification : JPEG, PNG ou PDF, 5 Mo, trois au plus."
            + " Avec assurance=true, l'attestation d'assurance : a tout moment, elle remplace la"
            + " precedente (role ARTISAN)",
        Map.of(
            "201",
            "Document enregistre dans l'espace prive",
            "400",
            "Contenu ni JPEG, ni PNG, ni PDF, fichier vide, trois documents deja envoyes"
                + " ou profil deja decide",
            "401",
            JETON,
            "403",
            ROLE_ARTISAN,
            "404",
            "Profil artisan introuvable",
            "413",
            "Fichier de plus de 5 Mo"));
    documenter(
        openApi,
        DOCUMENTS,
        PathItem::getGet,
        "Lister ses documents de verification, sans leur contenu (role ARTISAN)",
        Map.of("200", "Documents", "401", JETON, "403", ROLE_ARTISAN, "404", "Profil introuvable"));
    documenter(
        openApi,
        DOCUMENTS + "/{documentId}",
        PathItem::getDelete,
        "Retirer un de ses documents (role ARTISAN)",
        Map.of(
            "204",
            "Document et fichier supprimes",
            "401",
            JETON,
            "403",
            ROLE_ARTISAN,
            "404",
            "Document introuvable (ou d'un autre)"));
    documenter(
        openApi,
        "/api/artisans/moi/profil/reexamen",
        PathItem::getPost,
        "Demander un nouvel examen apres un refus : le profil repasse EN_ATTENTE (role ARTISAN)",
        Map.of(
            "200", "Profil EN_ATTENTE, motif efface",
            "400", "Le profil n'est pas refuse",
            "401", JETON,
            "403", ROLE_ARTISAN,
            "404", "Profil artisan introuvable"));
  }

  private static void documenterAdministrateur(OpenAPI openApi) {
    documenter(
        openApi,
        ADMIN_DOCUMENTS,
        PathItem::getGet,
        "Lister les documents d'un artisan a verifier (role ADMIN)",
        Map.of("200", "Documents", "401", JETON, "403", ROLE_ADMIN, "404", "Profil introuvable"));
    documenter(
        openApi,
        ADMIN_DOCUMENTS + "/{documentId}/contenu",
        PathItem::getGet,
        "Telecharger un document, en piece jointe et sans cache ; la lecture est journalisee"
            + " (role ADMIN)",
        Map.of(
            "200",
            "Contenu du document",
            "401",
            JETON,
            "403",
            ROLE_ADMIN,
            "404",
            "Document introuvable (ou d'un autre profil)"));
  }
}
