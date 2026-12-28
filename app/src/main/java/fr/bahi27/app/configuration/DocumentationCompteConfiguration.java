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
}
