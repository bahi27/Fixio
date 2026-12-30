package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentation des liens envoyes par email (mot de passe oublie, confirmation d'adresse). */
@Configuration
public class DocumentationCompteConfiguration {

  private static final String TROP = "Trop de demandes depuis cette adresse (5 par heure)";

  @Bean
  public OpenApiCustomizer documentationDesInvitations() {
    String lien = "Lien invalide, expire ou deja utilise";
    return openApi -> {
      documenter(
          openApi,
          "/api/admin/invitations",
          PathItem::getPost,
          "Preparer la fiche d'un artisan et obtenir le lien a lui envoyer (7 jours, une fois)",
          Map.of(
              "201", "Lien, montre une seule fois, et controle du SIRET dans l'annuaire",
              "400", "Donnees invalides, SIRET deja inscrit ou metier Autre",
              "401", "Jeton absent ou invalide",
              "403", "Role ADMIN requis"));
      documenter(
          openApi,
          "/api/auth/invitation",
          PathItem::getPost,
          "Lire la fiche preparee, avec le jeton du lien",
          Map.of("200", "Fiche preparee", "400", lien));
      documenter(
          openApi,
          "/api/auth/invitation/acceptation",
          PathItem::getPost,
          "Confirmer la fiche : cree le compte et le profil de l'artisan",
          Map.of(
              "204",
              "Compte et profil crees",
              "400",
              lien + ", ou donnees invalides",
              "429",
              TROP));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDesLiensParEmail() {
    return openApi -> {
      documenter(
          openApi,
          "/api/auth/mot-de-passe-oublie",
          PathItem::getPost,
          "Recevoir un lien de reinitialisation (meme reponse que l'adresse existe ou non)",
          Map.of(
              "202", "Demande prise en compte", "400", "Email absent ou mal forme", "429", TROP));
      documenter(
          openApi,
          "/api/auth/reinitialisation",
          PathItem::getPost,
          "Choisir un nouveau mot de passe avec le jeton du lien (1 h, usage unique)",
          Map.of(
              "204", "Mot de passe change, tous les appareils deconnectes",
              "400", "Lien invalide, expire ou deja utilise, ou mot de passe trop faible",
              "429", TROP));
      documenter(
          openApi,
          "/api/auth/confirmation-email",
          PathItem::getPost,
          "Confirmer son adresse email avec le jeton du lien (48 h, usage unique)",
          Map.of(
              "204",
              "Adresse confirmee",
              "400",
              "Lien invalide, expire ou deja utilise",
              "429",
              TROP));
      documenter(
          openApi,
          "/api/utilisateurs/moi/confirmation-email",
          PathItem::getPost,
          "Recevoir un nouveau lien de confirmation (l'ancien ne vaut plus rien)",
          Map.of(
              "202",
              "Lien envoye si l'adresse n'est pas deja confirmee",
              "401",
              "Jeton absent ou invalide",
              "429",
              TROP));
      documenter(
          openApi,
          "/api/utilisateurs/moi/email",
          PathItem::getPost,
          "Changer d'adresse : mot de passe exige, lien envoye a la nouvelle adresse (24 h)."
              + " Le lien se confirme par /api/auth/confirmation-email.",
          Map.of(
              "202",
              "Lien envoye ; l'adresse du compte change au clic",
              "400",
              "Mot de passe incorrect, adresse invalide, deja prise ou identique",
              "401",
              "Jeton absent ou invalide",
              "429",
              TROP));
    };
  }

  private static final String JETON = "Jeton absent ou invalide";

  @Bean
  public OpenApiCustomizer documentationDesPhotosDeProfil() {
    String sienne = "/api/utilisateurs/moi/photo";
    String role = "Role CLIENT ou ARTISAN requis";
    return openApi -> {
      documenter(
          openApi,
          sienne,
          PathItem::getPost,
          "Mettre ou remplacer sa photo de profil (JPEG, PNG ou WebP, 5 Mo au plus) : analysee,"
              + " sans position GPS, reduite a 512 px (sauf WebP)",
          Map.of(
              "200",
              "Compte a jour, avec l'adresse de la photo",
              "400",
              "Format, taille ou contenu refuse",
              "401",
              JETON,
              "403",
              role));
      documenter(
          openApi,
          sienne,
          PathItem::getGet,
          "Lire sa photo de profil",
          Map.of("200", "Image", "401", JETON, "403", role, "404", "Aucune photo"));
      documenter(
          openApi,
          sienne,
          PathItem::getDelete,
          "Retirer sa photo de profil",
          Map.of("204", "Photo effacee", "401", JETON, "403", role));
      documenter(
          openApi,
          "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/photo",
          PathItem::getGet,
          "Lire la photo de l'artisan dont on a recu une offre (role CLIENT)",
          Map.of(
              "200", "Image",
              "401", JETON,
              "403", "Role CLIENT requis",
              "404", "Offre d'un autre client, introuvable, ou artisan sans photo"));
      documenter(
          openApi,
          "/api/artisans/moi/missions/{missionId}/photo",
          PathItem::getGet,
          "Lire la photo du client de sa mission (role ARTISAN)",
          Map.of(
              "200", "Image",
              "401", JETON,
              "403", "Role ARTISAN requis",
              "404", "Mission d'un autre artisan, introuvable, ou client sans photo"));
    };
  }
}
