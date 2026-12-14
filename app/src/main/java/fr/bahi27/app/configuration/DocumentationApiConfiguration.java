package fr.bahi27.app.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Map;
import java.util.function.Function;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Resume et codes de retour de chaque endpoint. Centralise ici car springdoc vit dans app et non
 * dans web.
 */
@Configuration
public class DocumentationApiConfiguration {

  @Bean
  public OpenApiCustomizer documentationDesEndpoints() {
    return openApi -> {
      documenter(
          openApi,
          "/api/auth/inscription",
          PathItem::getPost,
          "Creer un compte CLIENT ou ARTISAN",
          Map.of("201", "Compte cree", "400", "Donnees invalides ou email deja utilise"));
      documenter(
          openApi,
          "/api/auth/connexion",
          PathItem::getPost,
          "Se connecter et obtenir un jeton",
          Map.of("200", "Jeton delivre", "400", "Email ou mot de passe incorrect"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getGet,
          "Consulter son profil",
          Map.of("200", "Profil de l'utilisateur connecte", "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getPut,
          "Modifier son profil",
          Map.of(
              "200", "Profil modifie",
              "400", "Donnees invalides ou email deja utilise",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi",
          PathItem::getDelete,
          "Desactiver son compte",
          Map.of(
              "204", "Compte desactive et jetons revoques",
              "401", "Jeton absent ou invalide"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDeLaSession() {
    return openApi -> {
      documenter(
          openApi,
          "/api/auth/session",
          PathItem::getGet,
          "Savoir qui est connecte (tous les roles)",
          Map.of("200", "Utilisateur connecte", "401", "Jeton ou cookie absent ou invalide"));
      documenter(
          openApi,
          "/api/csrf",
          PathItem::getGet,
          "Obtenir le jeton CSRF de la session du site, a renvoyer dans X-CSRF-Token",
          Map.of("200", "Jeton CSRF", "401", "Jeton ou cookie absent ou invalide"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesAdresses() {
    return openApi -> {
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses",
          PathItem::getGet,
          "Lister ses adresses",
          Map.of("200", "Adresses de l'utilisateur connecte", "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses",
          PathItem::getPost,
          "Ajouter une adresse",
          Map.of(
              "201", "Adresse creee",
              "400", "Donnees invalides",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses/{adresseId}/defaut",
          PathItem::getPut,
          "Definir une adresse par defaut",
          Map.of(
              "200", "Adresse par defaut mise a jour",
              "404", "Adresse introuvable (ou d'un autre utilisateur)",
              "401", "Jeton absent ou invalide"));
      documenter(
          openApi,
          "/api/utilisateurs/moi/adresses/{adresseId}",
          PathItem::getDelete,
          "Supprimer une adresse",
          Map.of(
              "204", "Adresse supprimee",
              "400", "Adresse par defaut a remplacer avant de la supprimer",
              "404", "Adresse introuvable (ou d'un autre utilisateur)",
              "401", "Jeton absent ou invalide"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDuCatalogue() {
    return openApi -> {
      documenter(
          openApi,
          "/api/categories",
          PathItem::getGet,
          "Lister les categories de metier (public, pagine)",
          Map.of(
              "200", "Page de categories",
              "400", "Pagination invalide (taille maximale 50)"));
      documenter(
          openApi,
          "/api/specialites",
          PathItem::getGet,
          "Lister les specialites, filtrables par categorie (public, pagine)",
          Map.of(
              "200", "Page de specialites",
              "400", "Pagination invalide (taille maximale 50)"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationAdminDuCatalogue() {
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/categories",
          PathItem::getPost,
          "Creer une categorie (role ADMIN)",
          Map.of(
              "201", "Categorie creee",
              "400", "Donnees invalides ou nom deja utilise",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/admin/categories/{categorieId}",
          PathItem::getPut,
          "Modifier une categorie (role ADMIN)",
          Map.of(
              "200", "Categorie modifiee",
              "400", "Donnees invalides ou nom deja utilise",
              "404", "Categorie introuvable",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/admin/specialites",
          PathItem::getPost,
          "Creer une specialite (role ADMIN)",
          Map.of(
              "201", "Specialite creee",
              "400", "Donnees invalides, categorie introuvable ou nom deja utilise",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/admin/specialites/{specialiteId}",
          PathItem::getPut,
          "Modifier une specialite (role ADMIN)",
          Map.of(
              "200", "Specialite modifiee",
              "400", "Donnees invalides ou nom deja utilise",
              "404", "Specialite introuvable",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDuProfilArtisan() {
    return openApi -> {
      documenter(
          openApi,
          "/api/artisans/moi/profil",
          PathItem::getPost,
          "Creer son profil artisan, statut EN_ATTENTE (role ARTISAN)",
          Map.of(
              "201", "Profil cree en attente de verification",
              "400", "SIRET invalide ou deja utilise, ou profil deja existant pour cet utilisateur",
              "401", "Jeton absent ou invalide",
              "403", "Role ARTISAN requis"));
      documenter(
          openApi,
          "/api/artisans/moi/profil",
          PathItem::getGet,
          "Consulter son propre profil artisan (role ARTISAN)",
          Map.of(
              "200", "Profil complet, SIRET compris",
              "404", "Aucun profil artisan pour cet utilisateur",
              "401", "Jeton absent ou invalide",
              "403", "Role ARTISAN requis"));
      documenter(
          openApi,
          "/api/artisans/moi/profil",
          PathItem::getPut,
          "Modifier nom d'affichage, ville, description et disponibilite de son profil (role"
              + " ARTISAN)",
          Map.of(
              "200", "Profil modifie",
              "400", "Donnees invalides",
              "404", "Aucun profil artisan pour cet utilisateur",
              "401", "Jeton absent ou invalide",
              "403", "Role ARTISAN requis"));
      documenter(
          openApi,
          "/api/artisans/moi/profil/siret",
          PathItem::getPut,
          "Changer son SIRET ; un profil verifie repasse EN_ATTENTE (role ARTISAN)",
          Map.of(
              "200", "SIRET modifie et statut remis en attente si le profil etait verifie",
              "400", "SIRET invalide ou deja utilise",
              "404", "Aucun profil artisan pour cet utilisateur",
              "401", "Jeton absent ou invalide",
              "403", "Role ARTISAN requis"));
      documenter(
          openApi,
          "/api/artisans/moi/profil/specialites",
          PathItem::getPut,
          "Remplacer ses specialites, tarif indicatif en centimes et annees d'experience"
              + " (role ARTISAN)",
          Map.of(
              "200", "Specialites du profil mises a jour",
              "400", "Specialite introuvable, doublon, tarif nul ou negatif",
              "404", "Aucun profil artisan pour cet utilisateur",
              "401", "Jeton absent ou invalide",
              "403", "Role ARTISAN requis"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationAdminDesArtisans() {
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/artisans",
          PathItem::getGet,
          "Lister les artisans par statut de verification, EN_ATTENTE par defaut (role ADMIN)",
          Map.of(
              "200", "Page d'artisans, les plus anciens d'abord",
              "400", "Statut inconnu ou pagination invalide (taille maximale 50)",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/admin/artisans/{profilId}/verification",
          PathItem::getPut,
          "Verifier un artisan, VERIFIE ou REFUSE avec un motif lu par l'artisan (role ADMIN)",
          Map.of(
              "200",
                  "Statut mis a jour, documents a supprimer apres le delai, decision journalisee",
              "400", "Statut cible invalide, refus sans motif ou transition interdite",
              "404", "Profil artisan introuvable",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDeLaRechercheDesArtisans() {
    return openApi -> {
      documenter(
          openApi,
          "/api/artisans",
          PathItem::getGet,
          "Rechercher des artisans verifies par specialite et ville (connecte, pagine)",
          Map.of(
              "200",
                  "Page d'artisans publics : nom d'affichage, description, specialites,"
                      + " tarif indicatif, ville et note moyenne",
              "400", "Parametre manquant, ville vide ou pagination invalide (taille maximale 50)",
              "401", "Jeton absent ou invalide"));
    };
  }

  /** Partage avec les autres classes de documentation du package. */
  static void documenter(
      OpenAPI openApi,
      String chemin,
      Function<PathItem, Operation> methode,
      String resume,
      Map<String, String> codes) {
    Operation operation = methode.apply(openApi.getPaths().get(chemin));
    operation.setSummary(resume);
    codes.forEach(
        (code, description) ->
            operation
                .getResponses()
                .addApiResponse(code, new ApiResponse().description(description)));
  }
}
