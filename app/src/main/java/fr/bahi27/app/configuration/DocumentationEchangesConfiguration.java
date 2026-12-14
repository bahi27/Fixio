package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis de la messagerie et des notifications. */
@Configuration
public class DocumentationEchangesConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String PAGINATION = "Pagination invalide (taille max 50)";
  private static final String ADMIN = "Role ADMIN requis";
  private static final String COMPTE = "Role CLIENT ou ARTISAN requis";

  @Bean
  public OpenApiCustomizer documentationDeLaMessagerie() {
    return openApi -> {
      documenterConversation(openApi, "clients", "CLIENT");
      documenterConversation(openApi, "artisans", "ARTISAN");
    };
  }

  private static void documenterConversation(OpenAPI openApi, String espace, String role) {
    String chemin = "/api/" + espace + "/moi/missions/{missionId}/messages";
    String introuvable = "Mission introuvable (ou dont on n'est pas participant)";
    documenter(
        openApi,
        chemin,
        PathItem::getGet,
        "Messages de la mission, les plus recents d'abord (role " + role + ")",
        Map.of(
            "200", "Page de messages",
            "400", PAGINATION,
            "401", JETON,
            "403", "Role " + role + " requis",
            "404", introuvable));
    documenter(
        openApi,
        chemin,
        PathItem::getPost,
        "Ecrire un message texte, sans coordonnees, mission acceptee et non close (role "
            + role
            + ")",
        Map.of(
            "201",
            "Message enregistre, l'autre participant est prevenu",
            "400",
            "Message vide, trop long, avec coordonnees ou conversation close",
            "401",
            JETON,
            "403",
            "Role " + role + " requis",
            "404",
            introuvable,
            "429",
            "Plus de 30 messages par heure"));
    documenter(
        openApi,
        chemin + "/{messageId}/signalement",
        PathItem::getPost,
        "Signaler a l'administration un message de l'autre participant (role " + role + ")",
        Map.of(
            "200", "Message signale",
            "400", "Message dont on est l'auteur",
            "401", JETON,
            "403", "Role " + role + " requis",
            "404", "Mission ou message introuvable"));
  }

  @Bean
  public OpenApiCustomizer documentationDeLaModerationDesMessages() {
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/messages/signales",
          PathItem::getGet,
          "Messages signales en attente de decision (role ADMIN)",
          Map.of("200", "Page de messages", "400", PAGINATION, "401", JETON, "403", ADMIN));
      documenter(
          openApi,
          "/api/admin/messages/{messageId}/masquer",
          PathItem::getPost,
          "Masquer un message : son texte n'est plus montre ; journalise (role ADMIN)",
          Map.of(
              "200", "Message masque", "401", JETON, "403", ADMIN, "404", "Message introuvable"));
      documenter(
          openApi,
          "/api/admin/messages/{messageId}/classer",
          PathItem::getPost,
          "Classer un signalement sans suite ; journalise (role ADMIN)",
          Map.of(
              "200", "Signalement classe",
              "400", "Aucun signalement en attente",
              "401", JETON,
              "403", ADMIN,
              "404", "Message introuvable"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesNotifications() {
    return openApi -> {
      String base = "/api/utilisateurs/moi/notifications";
      documenter(
          openApi,
          base,
          PathItem::getGet,
          "Ses notifications, les plus recentes d'abord (role CLIENT ou ARTISAN)",
          Map.of("200", "Page de notifications", "400", PAGINATION, "401", JETON, "403", COMPTE));
      documenter(
          openApi,
          base + "/non-lues",
          PathItem::getGet,
          "Nombre de notifications non lues, pour la pastille (role CLIENT ou ARTISAN)",
          Map.of("200", "Nombre", "401", JETON, "403", COMPTE));
      documenter(
          openApi,
          base + "/{notificationId}/lue",
          PathItem::getPost,
          "Marquer une notification comme lue (role CLIENT ou ARTISAN)",
          Map.of(
              "200",
              "Notification lue",
              "401",
              JETON,
              "403",
              COMPTE,
              "404",
              "Notification introuvable (ou d'un autre compte)"));
      documenter(
          openApi,
          base + "/lues",
          PathItem::getPost,
          "Tout marquer comme lu (role CLIENT ou ARTISAN)",
          Map.of("204", "Notifications lues", "401", JETON, "403", COMPTE));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesPreferencesDeNotification() {
    return openApi -> {
      String chemin = "/api/utilisateurs/moi/preferences-notification";
      documenter(
          openApi,
          chemin,
          PathItem::getGet,
          "Emails acceptes par categorie : offres, messages, missions (role CLIENT ou ARTISAN)",
          Map.of("200", "Preferences", "401", JETON, "403", COMPTE));
      documenter(
          openApi,
          chemin,
          PathItem::getPut,
          "Choisir les emails recus ; les notifications dans le site restent (CLIENT ou ARTISAN)",
          Map.of(
              "200",
              "Preferences enregistrees",
              "400",
              "Choix manquant",
              "401",
              JETON,
              "403",
              COMPTE));
    };
  }
}
