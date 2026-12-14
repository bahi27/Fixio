package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints du paiement. */
@Configuration
public class DocumentationPaiementConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String CLIENT = "/api/clients/moi/missions/{missionId}/paiement";
  private static final String INTROUVABLE = "Mission introuvable (ou d'un autre participant)";
  private static final String ADMIN = "Role ADMIN requis";
  private static final String PRESTATAIRE = "Prestataire de paiement indisponible, rien n'a change";

  @Bean
  public OpenApiCustomizer documentationDuPaiementClient() {
    return openApi -> {
      documenter(
          openApi,
          CLIENT,
          PathItem::getGet,
          "Paiement de la mission (null avant le premier essai) et paiement en ligne actif (CLIENT)",
          Map.of(
              "200",
              "Paiement ou null",
              "401",
              JETON,
              "403",
              "Role CLIENT requis",
              "404",
              INTROUVABLE));
      documenter(
          openApi,
          CLIENT,
          PathItem::getPost,
          "Ouvrir la page de paiement hebergee par le prestataire (role CLIENT)",
          Map.of(
              "201",
              "Adresse de la page de paiement",
              "400",
              "Paiement en ligne inactif, mission close ou deja payee",
              "401",
              JETON,
              "403",
              "Role CLIENT requis",
              "404",
              INTROUVABLE,
              "503",
              PRESTATAIRE));
      documenter(
          openApi,
          CLIENT + "/fin",
          PathItem::getPost,
          "Confirmer la fin : les fonds sont liberes et verses a l'artisan (role CLIENT)",
          Map.of(
              "200", "Paiement libere",
              "400", "Mission non terminee, paiement non recu ou en litige",
              "401", JETON,
              "403", "Role CLIENT requis",
              "404", INTROUVABLE));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDuPaiementArtisan() {
    return openApi -> {
      documenter(
          openApi,
          "/api/artisans/moi/missions/{missionId}/paiement",
          PathItem::getGet,
          "Paiement d'une de ses missions (role ARTISAN)",
          Map.of(
              "200",
              "Paiement ou null",
              "401",
              JETON,
              "403",
              "Role ARTISAN requis",
              "404",
              INTROUVABLE));
      documenter(
          openApi,
          "/api/artisans/moi/paiements",
          PathItem::getGet,
          "Ses paiements, les plus recents d'abord (role ARTISAN)",
          Map.of(
              "200", "Page de paiements",
              "400", "Pagination invalide (taille max 50)",
              "401", JETON,
              "403", "Role ARTISAN requis ou profil non verifie"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesPaiementsAdmin() {
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/paiements",
          PathItem::getGet,
          "Paiements filtres par statut et litige, les plus recents d'abord (role ADMIN)",
          Map.of(
              "200",
              "Page de paiements",
              "400",
              "Filtre ou pagination invalide",
              "401",
              JETON,
              "403",
              ADMIN));
      documenter(
          openApi,
          "/api/admin/paiements/{paiementId}/liberation",
          PathItem::getPost,
          "Liberer un paiement recu, litige compris ; journalise (role ADMIN)",
          Map.of(
              "200",
              "Paiement libere",
              "400",
              "Paiement non recu",
              "401",
              JETON,
              "403",
              ADMIN,
              "404",
              "Paiement introuvable"));
      documenter(
          openApi,
          "/api/admin/paiements/{paiementId}/remboursement",
          PathItem::getPost,
          "Rembourser integralement un paiement recu ou libere, avant le versement ; journalise",
          Map.of(
              "200",
              "Paiement rembourse, versement a l'artisan abandonne",
              "400",
              "Paiement non recu, ou versement en cours ou deja fait (l'annuler d'abord)",
              "401",
              JETON,
              "403",
              ADMIN,
              "404",
              "Paiement introuvable",
              "503",
              PRESTATAIRE));
      documenter(
          openApi,
          "/api/paiements/webhook",
          PathItem::getPost,
          "Webhook du prestataire, public et authentifie par l'en-tete Stripe-Signature",
          Map.of(
              "204",
              "Evenement traite, ou deja recu",
              "400",
              "Signature absente, fausse ou trop ancienne"));
    };
  }
}
