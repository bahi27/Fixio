package fr.bahi27.app.configuration;

import static fr.bahi27.app.configuration.DocumentationApiConfiguration.documenter;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Resume, codes de retour et role requis des endpoints des missions. */
@Configuration
public class DocumentationMissionConfiguration {

  private static final String JETON = "Jeton absent ou invalide";
  private static final String ROLE_CLIENT = "Role CLIENT requis";
  private static final String ROLE_ARTISAN = "Role ARTISAN requis";
  private static final String MISSIONS_CLIENT = "/api/clients/moi/missions";
  private static final String MISSIONS_ARTISAN = "/api/artisans/moi/missions";
  private static final String MISSION_INTROUVABLE = "Mission introuvable (ou d'un autre)";
  private static final String CONFLIT = "Mission modifiee en meme temps par une autre operation";

  @Bean
  public OpenApiCustomizer documentationDesAccueils() {
    return openApi -> {
      documenter(
          openApi,
          "/api/clients/moi/accueil",
          PathItem::getGet,
          "Accueil du client : ses 20 dernieres demandes avec leur etat et son prochain rendez-vous"
              + " (role CLIENT)",
          Map.of(
              "200",
              "Demandes, offres en attente et prochain rendez-vous",
              "401",
              JETON,
              "403",
              ROLE_CLIENT));
      documenter(
          openApi,
          "/api/artisans/moi/accueil",
          PathItem::getGet,
          "Accueil de l'artisan : ses rendez-vous a venir et les dernieres demandes de ses metiers"
              + " (role ARTISAN)",
          Map.of(
              "200",
              "Rendez-vous et nouvelles demandes (vides tant que le profil n'est pas verifie)",
              "401",
              JETON,
              "403",
              ROLE_ARTISAN));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDeLAcceptation() {
    return openApi ->
        documenter(
            openApi,
            "/api/clients/moi/demandes/{demandeId}/offres/{offreId}/acceptation",
            PathItem::getPost,
            "Accepter une offre : les autres sont refusees, la demande est attribuee et la mission"
                + " creee (role CLIENT)",
            Map.of(
                "200",
                    "Offre ACCEPTEE, demande ATTRIBUEE et mission PLANIFIEE, en une seule transaction",
                "400", "Offre expiree ou plus en attente, ou demande non publiee",
                "401", JETON,
                "403", ROLE_CLIENT,
                "404", "Demande ou offre introuvable (ou d'un autre client)",
                "409", "Une autre acceptation ou annulation est passee en meme temps"));
  }

  @Bean
  public OpenApiCustomizer documentationDesActionsSurLesMissions() {
    return openApi -> {
      documenter(
          openApi,
          MISSIONS_ARTISAN + "/{missionId}/planification",
          PathItem::getPut,
          "Fixer ou deplacer la date d'intervention, avant le demarrage (role ARTISAN)",
          Map.of(
              "200", "Mission PLANIFIEE avec sa date",
              "400", "Date absente ou passee, ou mission deja commencee",
              "401", JETON,
              "403", ROLE_ARTISAN,
              "404", MISSION_INTROUVABLE,
              "409", CONFLIT));
      documenter(
          openApi,
          MISSIONS_ARTISAN + "/{missionId}/demarrage",
          PathItem::getPost,
          "Demarrer une mission dont la date est fixee (role ARTISAN)",
          Map.of(
              "200", "Mission EN_COURS",
              "400", "Date pas encore fixee ou mission deja commencee",
              "401", JETON,
              "403", ROLE_ARTISAN,
              "404", MISSION_INTROUVABLE,
              "409", CONFLIT));
      documenter(
          openApi,
          MISSIONS_ARTISAN + "/{missionId}/fin",
          PathItem::getPost,
          "Terminer une mission en cours ; la demande passe TERMINEE (role ARTISAN)",
          Map.of(
              "200", "Mission TERMINEE",
              "400", "Mission qui n'est pas en cours",
              "401", JETON,
              "403", ROLE_ARTISAN,
              "404", MISSION_INTROUVABLE,
              "409", CONFLIT));
      documenter(
          openApi,
          MISSIONS_ARTISAN + "/{missionId}/annulation",
          PathItem::getPost,
          "Annuler une mission planifiee ou en cours ; la demande passe ANNULEE (role ARTISAN)",
          Map.of(
              "200", "Mission ANNULEE",
              "400", "Mission deja terminee ou annulee",
              "401", JETON,
              "403", ROLE_ARTISAN,
              "404", MISSION_INTROUVABLE,
              "409", CONFLIT));
      documenter(
          openApi,
          MISSIONS_CLIENT + "/{missionId}/annulation",
          PathItem::getPost,
          "Annuler une mission pas encore commencee ; la demande passe ANNULEE (role CLIENT)",
          Map.of(
              "200", "Mission ANNULEE",
              "400", "Mission deja commencee, terminee ou annulee",
              "401", JETON,
              "403", ROLE_CLIENT,
              "404", MISSION_INTROUVABLE,
              "409", CONFLIT));
    };
  }

  @Bean
  public OpenApiCustomizer documentationDeLaConsultationDesMissions() {
    return openApi -> {
      documenter(
          openApi,
          MISSIONS_CLIENT,
          PathItem::getGet,
          "Lister ses missions, les plus recentes d'abord (role CLIENT, pagine)",
          Map.of(
              "200",
              "Page de missions, sans rue ni coordonnees",
              "400",
              "Pagination invalide (taille maximale 50)",
              "401",
              JETON,
              "403",
              ROLE_CLIENT));
      documenter(
          openApi,
          MISSIONS_CLIENT + "/{missionId}",
          PathItem::getGet,
          "Consulter une de ses missions ; coordonnees si PLANIFIEE ou EN_COURS (role CLIENT)",
          Map.of(
              "200", "Mission, adresse, nom d'affichage et telephone de l'artisan",
              "401", JETON,
              "403", ROLE_CLIENT,
              "404", MISSION_INTROUVABLE));
      documenter(
          openApi,
          MISSIONS_ARTISAN,
          PathItem::getGet,
          "Lister ses missions, les plus recentes d'abord (role ARTISAN, pagine)",
          Map.of(
              "200",
              "Page de missions, sans rue ni coordonnees",
              "400",
              "Pagination invalide (taille maximale 50)",
              "401",
              JETON,
              "403",
              ROLE_ARTISAN));
      documenter(
          openApi,
          MISSIONS_ARTISAN + "/{missionId}",
          PathItem::getGet,
          "Consulter une de ses missions ; coordonnees si PLANIFIEE ou EN_COURS (role ARTISAN)",
          Map.of(
              "200", "Mission, adresse, prenom et telephone du client",
              "401", JETON,
              "403", ROLE_ARTISAN,
              "404", MISSION_INTROUVABLE));
    };
  }
}
