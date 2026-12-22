package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.security.RoutesPubliques;
import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiteWeb;
import fr.bahi27.app.support.Visiteurs;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** En developpement (profil dev, celui de ./run.sh) la documentation est ouverte sans jeton. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@Testcontainers
class OpenApiIntegrationTest {

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;

  @Test
  void openApiDocsAccessible() throws Exception {
    HttpResponse<String> response = obtenir("/v3/api-docs");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("\"openapi\":\"3.");
    assertThat(response.body()).contains("\"title\":\"Coup de Pro API\"");
    assertThat(response.body()).contains("\"version\":\"0.0.1-SNAPSHOT\"");
  }

  @Test
  void swaggerUiAccessible() throws Exception {
    HttpResponse<String> response = obtenir("/swagger-ui/index.html");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("swagger-ui");
  }

  /** L'adresse indiquee dans le README doit s'ouvrir sans jeton, redirection suivie. */
  @Test
  void swaggerUiHtmlS_ouvre_sans_jeton() throws Exception {
    HttpResponse<String> response = obtenir("/swagger-ui.html");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body()).contains("swagger-ui");
  }

  @Test
  void toutes_les_ressources_chargees_par_la_page_sont_publiques() throws Exception {
    assertThat(obtenir("/v3/api-docs/swagger-config").statusCode()).isEqualTo(200);
    assertThat(obtenir("/swagger-ui/swagger-initializer.js").statusCode()).isEqualTo(200);
    assertThat(obtenir("/swagger-ui/swagger-ui.css").statusCode()).isEqualTo(200);
  }

  @Test
  void la_documentation_explique_le_bouton_authorize_et_le_format_du_jeton() throws Exception {
    String corps = obtenir("/v3/api-docs").body();

    assertThat(corps).contains("\"securitySchemes\"").contains("\"scheme\":\"bearer\"");
    assertThat(corps).contains("Authorize").contains("Authorization: Bearer");
  }

  @Test
  void chaqueEndpointEstDocumenteAvecUnResumeEtSesCodes() throws Exception {
    HttpResponse<String> response = obtenir("/v3/api-docs");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.body())
        .contains("Creer un compte CLIENT ou ARTISAN")
        .contains("Se connecter et obtenir un jeton")
        .contains("Consulter son profil")
        .contains("Modifier son profil")
        .contains("Desactiver son compte")
        .contains("Lister ses adresses")
        .contains("Ajouter une adresse")
        .contains("Definir une adresse par defaut")
        .contains("Supprimer une adresse")
        .contains("Lister les categories de metier (public, pagine)")
        .contains("Lister les specialites, filtrables par categorie (public, pagine)")
        .contains("Page de categories")
        .contains("Pagination invalide (taille maximale 50)")
        .contains("Creer une categorie (role ADMIN)")
        .contains("Modifier une categorie (role ADMIN)")
        .contains("Creer une specialite (role ADMIN)")
        .contains("Modifier une specialite (role ADMIN)")
        .contains("Role ADMIN requis")
        .contains("Creer son profil artisan, statut EN_ATTENTE (role ARTISAN)")
        .contains("Consulter son propre profil artisan (role ARTISAN)")
        .contains("Modifier nom d'affichage, ville, description et disponibilite de son profil")
        .contains("Changer son SIRET ; un profil verifie repasse EN_ATTENTE (role ARTISAN)")
        .contains("Remplacer ses specialites, tarif indicatif en centimes et annees d'experience")
        .contains("Verifier un artisan, VERIFIE ou REFUSE avec un motif lu par l'artisan")
        .contains("Envoyer un document de verification : JPEG, PNG ou PDF, 5 Mo, trois au plus")
        .contains("Telecharger un document, en piece jointe et sans cache")
        .contains("Demander un nouvel examen apres un refus")
        .contains("Consulter le journal d'audit")
        .contains("Lister les comptes, filtres par role, statut et email complet")
        .contains("Suspendre un compte actif et revoquer toutes ses sessions")
        .contains("Reactiver un compte suspendu (role ADMIN)")
        .contains("Lister les demandes, filtrees par statut, specialite, client et masquage")
        .contains("Lister les offres, filtrees par statut, demande et artisan")
        .contains("Lister les missions, filtrees par statut et offre")
        .contains("Masquer une demande publiee : les artisans ne la voient plus")
        .contains("Rendre une demande masquee aux artisans (role ADMIN)")
        .contains(
            "Annuler une mission planifiee ou en cours avec un motif lu par les deux participants")
        .contains("Rechercher des artisans verifies par specialite et ville (connecte, pagine)")
        .contains("Role ARTISAN requis")
        .contains("Compte cree")
        .contains("Email ou mot de passe incorrect")
        .contains("Jeton absent ou invalide")
        .contains("Adresse supprimee");
  }

  @Test
  void chaqueEndpointDesDemandesDuClientEstDocumenteAvecSonRole() throws Exception {
    HttpResponse<String> response = obtenir("/v3/api-docs");

    assertThat(response.body())
        .contains("Creer une demande en brouillon (role CLIENT)")
        .contains("Lister ses demandes, les plus recentes d'abord (role CLIENT, pagine)")
        .contains("Consulter une de ses demandes (role CLIENT)")
        .contains("Modifier une demande en brouillon (role CLIENT)")
        .contains("Publier une demande en brouillon (role CLIENT)")
        .contains("Annuler une demande en brouillon ou publiee (role CLIENT)")
        .contains("Role CLIENT requis")
        .contains("Demande introuvable (ou d'un autre client)")
        .contains("Joindre une image JPEG, PNG ou WebP a une demande en brouillon (role CLIENT)")
        .contains("Lister les pieces jointes d'une demande, 5 au plus (role CLIENT)")
        .contains("Telecharger une piece jointe de sa demande (role CLIENT)")
        .contains("Supprimer une piece jointe d'une demande en brouillon (role CLIENT)")
        .contains(
            "Telecharger une piece jointe d'une demande accessible a l'artisan (role ARTISAN)")
        .contains("Consulter une demande accessible et ses photos (role ARTISAN)")
        .contains("Role ARTISAN et profil verifie requis")
        .contains(
            "Proposer une offre sur une demande publiee de sa specialite (role ARTISAN, verifie)")
        .contains("Lister ses offres, les plus recentes d'abord (role ARTISAN, pagine)")
        .contains("Modifier son offre tant qu'elle est EN_ATTENTE (role ARTISAN, verifie)")
        .contains("Retirer son offre ; elle ne pourra pas etre refaite (role ARTISAN)")
        .contains("Lister les offres recues sur sa demande, artisan en champs publics")
        .contains(
            "Accepter une offre : les autres sont refusees, la demande est attribuee et la mission creee");
  }

  @Test
  void chaqueEndpointDesMissionsEstDocumenteAvecSonRole() throws Exception {
    assertThat(obtenir("/v3/api-docs").body())
        .contains("Lister ses missions, les plus recentes d'abord (role CLIENT, pagine)")
        .contains("Lister ses missions, les plus recentes d'abord (role ARTISAN, pagine)")
        .contains("coordonnees si PLANIFIEE ou EN_COURS (role CLIENT)")
        .contains("coordonnees si PLANIFIEE ou EN_COURS (role ARTISAN)")
        .contains("Fixer ou deplacer la date d'intervention, avant le demarrage (role ARTISAN)")
        .contains("Demarrer une mission dont la date est fixee (role ARTISAN)")
        .contains("Terminer une mission en cours ; la demande passe TERMINEE (role ARTISAN)")
        .contains("Annuler une mission planifiee ou en cours")
        .contains("Annuler une mission pas encore commencee");
  }

  @Test
  void chaqueEndpointDesVersementsEstDocumenteAvecSonRole() throws Exception {
    assertThat(obtenir("/v3/api-docs").body())
        .contains("Etat de son compte de versement, null avant la demande (role ARTISAN)")
        .contains("Recevoir ses paiements : cree le compte Express au besoin")
        .contains("Relire l'etat de son compte chez le prestataire, au retour de l'inscription")
        .contains("Lister ses versements : brut, commission, net et statut (role ARTISAN, pagine)")
        .contains("Lister les comptes de versement des artisans, filtres par etat (role ADMIN)")
        .contains("Lister les versements, filtres par statut, echecs compris (role ADMIN)")
        .contains("Relancer un versement tout de suite ; journalise (role ADMIN)")
        .contains("Annuler chez le prestataire un versement deja fait ; journalise (role ADMIN)")
        .contains("Role ARTISAN et profil verifie requis");
  }

  @Test
  void chaque_route_annonce_la_limitation_de_debit() throws Exception {
    JsonNode chemins = new ObjectMapper().readTree(obtenir("/v3/api-docs").body()).get("paths");

    for (Map.Entry<String, JsonNode> chemin : chemins.properties()) {
      for (Map.Entry<String, JsonNode> operation : chemin.getValue().properties()) {
        assertThat(operation.getValue().at("/responses/429/description").asString())
            .as(operation.getKey() + " " + chemin.getKey())
            .contains("Retry-After");
      }
    }
  }

  /** Le serveur de developpement est en HTTP : le cookie n'y exige pas HTTPS, et rien d'autre. */
  @Test
  void en_developpement_la_session_du_site_fonctionne_en_http() throws Exception {
    SiteWeb site = new SiteWeb(port, "bahi27_session");
    new ComptesDeTest(new RequetesHttp(port), utilisateurRepository, passwordHasher)
        .inscrireEtConnecter("dev@exemple.fr", "CLIENT");

    HttpResponse<String> connexion =
        site.connecter("dev@exemple.fr", ComptesDeTest.MOT_DE_PASSE, SiteWeb.ORIGINE);

    assertThat(connexion.headers().firstValue("Set-Cookie").orElseThrow())
        .contains("; HttpOnly", "; SameSite=Strict")
        .doesNotContain("Secure");
    assertThat(site.jetonCsrf(site.cookie(connexion))).isNotBlank();
  }

  /** Swagger n'envoie le jeton saisi dans Authorize qu'aux operations qui declarent l'exiger. */
  @Test
  void seules_les_routes_protegees_exigent_le_jeton() throws Exception {
    JsonNode chemins = new ObjectMapper().readTree(obtenir("/v3/api-docs").body()).get("paths");

    assertThat(chemins.size()).isPositive();
    for (Map.Entry<String, JsonNode> chemin : chemins.properties()) {
      boolean protegee = !RoutesPubliques.estPublique(chemin.getKey(), true);
      for (Map.Entry<String, JsonNode> operation : chemin.getValue().properties()) {
        assertThat(operation.getValue().at("/security/0/jeton").isArray())
            .as(operation.getKey() + " " + chemin.getKey())
            .isEqualTo(protegee);
      }
    }
    assertThat(chemins.at("/~1api~1utilisateurs~1moi/get/security/0/jeton").isArray()).isTrue();
    assertThat(chemins.at("/~1api~1auth~1connexion/post/security").isMissingNode()).isTrue();
  }

  @Test
  void le_jeton_saisi_survit_au_rechargement_de_la_page() throws Exception {
    assertThat(obtenir("/v3/api-docs/swagger-config").body())
        .contains("\"persistAuthorization\":true");
  }

  private HttpResponse<String> obtenir(String chemin) throws Exception {
    HttpRequest requete = Visiteurs.requete(port, chemin).GET().build();
    return HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
        .send(requete, HttpResponse.BodyHandlers.ofString());
  }
}
