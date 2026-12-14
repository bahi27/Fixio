package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints des avis. */
@Configuration
public class DocumentationAvisConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String AVIS_CLIENT = "/api/clients/moi/missions/{missionId}/avis";
  private static final String INTROUVABLE = "Mission introuvable (ou d'un autre client)";

  @Bean
  public OpenApiCustomizer documentationDesAvisDuClient() {
    return openApi -> {
      documenter(
          openApi,
          AVIS_CLIENT,
          PathItem::getGet,
          "Lire son avis sur une mission, null tant qu'il n'est pas donne (role CLIENT)",
          Map.of(
              "200",
              "Avis ou null",
              "401",
              JETON,
              "403",
              "Role CLIENT requis",
              "404",
              INTROUVABLE));
      documenter(
          openApi,
          AVIS_CLIENT,
          PathItem::getPost,
          "Noter l'artisan de 1 a 5 apres une mission terminee, une seule fois (role CLIENT)",
          Map.of(
              "201", "Avis enregistre, note du profil artisan recalculee",
              "400",
                  "Note hors 1-5, commentaire trop long, mission non terminee ou avis deja donne",
              "401", JETON,
              "403", "Role CLIENT requis",
              "404", INTROUVABLE));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesAvisRecusEtModeres() {
    return openApi -> {
      documenter(
          openApi,
          "/api/artisans/moi/avis",
          PathItem::getGet,
          "Avis visibles recus, les plus recents d'abord, sans rien sur le client (role ARTISAN)",
          Map.of(
              "200",
              "Page d'avis",
              "400",
              "Pagination invalide (taille max 50)",
              "401",
              JETON,
              "403",
              "Role ARTISAN requis"));
      documenter(
          openApi,
          "/api/admin/avis",
          PathItem::getGet,
          "Tous les avis, masques compris (role ADMIN)",
          Map.of(
              "200",
              "Page d'avis",
              "400",
              "Pagination invalide (taille max 50)",
              "401",
              JETON,
              "403",
              "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/admin/avis/{avisId}/masquer",
          PathItem::getPost,
          "Masquer un avis : il sort de la note de l'artisan ; journalise (role ADMIN)",
          Map.of(
              "200",
              "Avis masque",
              "401",
              JETON,
              "403",
              "Role ADMIN requis",
              "404",
              "Avis introuvable"));
    };
  }
}
