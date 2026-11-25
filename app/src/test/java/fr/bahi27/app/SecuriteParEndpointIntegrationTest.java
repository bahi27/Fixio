package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.InventaireRoutes;
import fr.bahi27.app.support.InventaireRoutes.Route;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Un jeton perime, revoque ou appartenant a un compte desactive ne passe aucune route protegee.
 *
 * <p>Les routes sont decouvertes a l'execution : un endpoint ajoute est couvert sans rien changer.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class SecuriteParEndpointIntegrationTest {

  private static final Pattern JETON = Pattern.compile("\"jeton\":\"([^\"]+)\"");
  private static final String MOT_DE_PASSE = "motdepasse-solide";
  private static final String RUE_VICTIME = "7 rue de la Victime";

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private ApplicationContext contexte;
  @Autowired private JetonRepository jetonRepository;
  @Autowired private JetonService jetonService;
  @Autowired private UtilisateurRepository utilisateurRepository;

  private RequetesHttp requetes;

  @BeforeEach
  void preparer() {
    requetes = new RequetesHttp(port);
  }

  @Test
  void un_jeton_expire_est_refuse_sur_toutes_les_routes_protegees() throws Exception {
    String email = "perime@exemple.fr";
    String jeton = inscrireEtConnecter(email);
    Long utilisateurId = utilisateurId(email);
    jetonRepository.supprimerParEmpreinte(jetonService.empreinte(jeton));
    jetonRepository.sauvegarder(
        new Jeton(
            utilisateurId,
            jetonService.empreinte(jeton),
            Instant.now().minusSeconds(7200),
            Instant.now().minusSeconds(60)));

    assertThat(routesQuiRepondentAutrementQue401(jeton)).isEmpty();
  }

  @Test
  void un_jeton_revoque_est_refuse_sur_toutes_les_routes_protegees() throws Exception {
    String jeton = inscrireEtConnecter("revoque.partout@exemple.fr");
    Jeton enBase = jetonRepository.trouverParEmpreinte(jetonService.empreinte(jeton)).orElseThrow();
    enBase.revoquer(Instant.now());
    jetonRepository.sauvegarder(enBase);

    assertThat(routesQuiRepondentAutrementQue401(jeton)).isEmpty();
  }

  @Test
  void un_compte_desactive_ne_donne_acces_a_aucune_route_protegee() throws Exception {
    String email = "desactive.partout@exemple.fr";
    String jeton = inscrireEtConnecter(email);
    Utilisateur utilisateur =
        utilisateurRepository.trouverParId(utilisateurId(email)).orElseThrow();
    utilisateur.desactiver();
    utilisateurRepository.sauvegarder(utilisateur);

    assertThat(routesQuiRepondentAutrementQue401(jeton)).isEmpty();
  }

  @Test
  void un_jeton_inconnu_est_refuse_sur_toutes_les_routes_protegees() throws Exception {
    assertThat(routesQuiRepondentAutrementQue401("jeton-qui-n-existe-pas")).isEmpty();
  }

  /** Avec son propre jeton valide, personne ne recoit les donnees d'un autre compte. */
  @Test
  void le_jeton_d_un_utilisateur_ne_donne_jamais_les_donnees_d_un_autre() throws Exception {
    String emailVictime = "victime.partout@exemple.fr";
    String jetonVictime = inscrireEtConnecter(emailVictime);
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            "/api/utilisateurs/moi/adresses",
            """
            {"libelle":"Domicile","rue":"%s","codePostal":"13001","ville":"Marseille",
             "pays":"France","parDefaut":true}
            """
                .formatted(RUE_VICTIME),
            jetonVictime);
    assertThat(creation.statusCode()).isEqualTo(201);

    String jetonIntrus = inscrireEtConnecter("intrus.partout@exemple.fr");
    List<String> fuites = new ArrayList<>();
    for (Route route : InventaireRoutes.protegees(contexte)) {
      HttpResponse<String> reponse =
          requetes.envoyer(route.methode(), route.chemin(), "{}", jetonIntrus);
      String corps = reponse.body() == null ? "" : reponse.body();
      if (corps.contains(emailVictime) || corps.contains(RUE_VICTIME)) {
        fuites.add(route.methode() + " " + route.chemin() + " -> " + reponse.statusCode());
      }
    }

    assertThat(fuites).as("routes qui exposent les donnees d'un autre compte").isEmpty();
  }

  /** Liste (methode, chemin, statut obtenu) des routes qui n'ont pas repondu 401. */
  private List<String> routesQuiRepondentAutrementQue401(String jeton) throws Exception {
    List<String> echecs = new ArrayList<>();
    for (Route route : InventaireRoutes.protegees(contexte)) {
      HttpResponse<String> reponse = requetes.envoyer(route.methode(), route.chemin(), "{}", jeton);
      if (reponse.statusCode() != 401) {
        echecs.add(route.methode() + " " + route.chemin() + " -> " + reponse.statusCode());
      }
    }
    return echecs;
  }

  private Long utilisateurId(String email) {
    return utilisateurRepository.trouverParEmail(email).orElseThrow().getId();
  }

  private String inscrireEtConnecter(String email) throws Exception {
    HttpResponse<String> creation =
        requetes.envoyer(
            "POST",
            "/api/auth/inscription",
            """
            {"email":"%s","motDePasse":"%s","nom":"Dupont","prenom":"Jean",
             "telephone":null,"role":"CLIENT"}
            """
                .formatted(email, MOT_DE_PASSE),
            null);
    assertThat(creation.statusCode()).isEqualTo(201);

    HttpResponse<String> connexion =
        requetes.envoyer(
            "POST",
            "/api/auth/connexion",
            """
            {"email":"%s","motDePasse":"%s"}
            """
                .formatted(email, MOT_DE_PASSE),
            null);
    assertThat(connexion.statusCode()).isEqualTo(200);
    Matcher matcher = JETON.matcher(connexion.body());
    assertThat(matcher.find()).isTrue();
    return matcher.group(1);
  }
}
