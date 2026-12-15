package fr.bahi27.app;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bahi27.app.support.ComptesDeTest;
import fr.bahi27.app.support.InventaireRoutes;
import fr.bahi27.app.support.InventaireRoutes.Route;
import fr.bahi27.app.support.RequetesHttp;
import fr.bahi27.app.support.SiteWeb;
import fr.bahi27.domain.user.Jeton;
import fr.bahi27.domain.user.JetonRepository;
import fr.bahi27.domain.user.JetonService;
import fr.bahi27.domain.user.PasswordHasher;
import fr.bahi27.domain.user.UtilisateurRepository;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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

/** Session du site par cookie, sans profil (comme en production). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class SessionWebIntegrationTest {

  private static final String PROFIL = "/api/utilisateurs/moi";
  private static final String MOT_DE_PASSE = ComptesDeTest.MOT_DE_PASSE;
  private static final String MODIFICATION =
      """
      {"email":"%s","nom":"Nouveau","prenom":"Jean","telephone":null}
      """;

  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17");

  @LocalServerPort private int port;

  @Autowired private ApplicationContext contexte;
  @Autowired private UtilisateurRepository utilisateurRepository;
  @Autowired private PasswordHasher passwordHasher;
  @Autowired private JetonRepository jetonRepository;
  @Autowired private JetonService jetonService;

  private SiteWeb site;
  private ComptesDeTest comptes;

  @BeforeEach
  void preparer() {
    site = new SiteWeb(port, "__Host-bahi27_session");
    comptes = new ComptesDeTest(new RequetesHttp(port), utilisateurRepository, passwordHasher);
  }

  @Test
  void la_connexion_du_site_pose_un_cookie_protege_sans_jeton_dans_le_corps() throws Exception {
    comptes.inscrireEtConnecter("cookie@exemple.fr", "CLIENT");

    HttpResponse<String> connexion =
        site.connecter("cookie@exemple.fr", MOT_DE_PASSE, SiteWeb.ORIGINE);

    assertThat(connexion.statusCode()).isEqualTo(200);
    assertThat(connexion.headers().firstValue("Set-Cookie").orElseThrow())
        .contains("; Path=/", "; Max-Age=86400", "; Secure", "; HttpOnly", "; SameSite=Strict")
        .doesNotContain("Domain=");
    String cookie = site.cookie(connexion);
    assertThat(cookie).hasSize(43);
    assertThat(connexion.body()).doesNotContain("\"jeton\"", cookie);
    HttpResponse<String> session =
        site.envoyer("GET", "/api/auth/session", null, cookie, null, null);
    assertThat(session.statusCode()).isEqualTo(200);
    assertThat(session.body()).contains("cookie@exemple.fr").doesNotContain(cookie, "\"jeton\"");
  }

  @Test
  void une_modification_exige_le_jeton_csrf_de_la_session_et_une_origine_connue() throws Exception {
    String cookie = ouvrirSession("csrf@exemple.fr");
    String csrf = site.jetonCsrf(cookie);
    String csrfAutrui = site.jetonCsrf(ouvrirSession("autrui@exemple.fr"));

    assertThat(modifier(cookie, null, SiteWeb.ORIGINE).statusCode()).isEqualTo(403);
    assertThat(modifier(cookie, "faux", SiteWeb.ORIGINE).statusCode()).isEqualTo(403);
    assertThat(modifier(cookie, csrfAutrui, SiteWeb.ORIGINE).statusCode()).isEqualTo(403);
    assertThat(modifier(cookie, csrf, null).statusCode()).isEqualTo(403);
    assertThat(modifier(cookie, csrf, "null").statusCode()).isEqualTo(403);
    assertThat(modifier(cookie, csrf, "https://pirate.example").statusCode()).isEqualTo(403);
    assertThat(nom("csrf@exemple.fr")).isEqualTo("Dupont");
    assertThat(modifier(cookie, csrf, SiteWeb.ORIGINE).statusCode()).isEqualTo(200);
    assertThat(nom("csrf@exemple.fr")).isEqualTo("Nouveau");
  }

  /** Parcourt les routes reelles : une nouvelle route de modification est couverte d'office. */
  @Test
  void aucune_route_de_modification_n_accepte_le_cookie_sans_jeton_csrf() throws Exception {
    String cookie = ouvrirSession("toutes.routes@exemple.fr");
    List<String> echecs = new ArrayList<>();
    for (Route route : InventaireRoutes.protegees(contexte)) {
      if (!"GET".equals(route.methode())) {
        int statut =
            site.envoyer(route.methode(), route.chemin(), "{}", cookie, null, SiteWeb.ORIGINE)
                .statusCode();
        if (statut != 403) {
          echecs.add(route.methode() + " " + route.chemin() + " -> " + statut);
        }
      }
    }

    assertThat(echecs).isEmpty();
    assertThat(site.envoyer("GET", PROFIL, null, cookie, null, null).statusCode()).isEqualTo(200);
  }

  @Test
  void la_connexion_du_site_est_refusee_sans_origine_connue() throws Exception {
    comptes.inscrireEtConnecter("origine@exemple.fr", "CLIENT");

    for (String origine : new String[] {null, "null", "https://pirate.example"}) {
      HttpResponse<String> reponse = site.connecter("origine@exemple.fr", MOT_DE_PASSE, origine);

      assertThat(reponse.statusCode()).isEqualTo(403);
      assertThat(reponse.headers().firstValue("Set-Cookie")).isEmpty();
    }
  }

  @Test
  void la_deconnexion_revoque_la_session_et_efface_le_cookie() throws Exception {
    String cookie = ouvrirSession("deconnexion@exemple.fr");

    HttpResponse<String> deconnexion = modifier("POST", "/api/auth/deconnexion", null, cookie);

    assertThat(deconnexion.statusCode()).isEqualTo(204);
    verifierCookieEfface(deconnexion);
    verifierSessionFermee(cookie);
  }

  @Test
  void changer_de_mot_de_passe_ferme_toutes_les_sessions() throws Exception {
    String cookie = ouvrirSession("mdp@exemple.fr");
    String autreAppareil =
        site.cookie(site.connecter("mdp@exemple.fr", MOT_DE_PASSE, SiteWeb.ORIGINE));
    String corps =
        "{\"ancienMotDePasse\":\"%s\",\"nouveauMotDePasse\":\"un-autre-mot-de-passe\"}"
            .formatted(MOT_DE_PASSE);

    HttpResponse<String> changement = modifier("PUT", PROFIL + "/mot-de-passe", corps, cookie);

    assertThat(changement.statusCode()).isEqualTo(204);
    verifierCookieEfface(changement);
    verifierSessionFermee(cookie);
    verifierSessionFermee(autreAppareil);
  }

  @Test
  void desactiver_son_compte_ferme_toutes_les_sessions() throws Exception {
    String cookie = ouvrirSession("depart@exemple.fr");
    String autreAppareil =
        site.cookie(site.connecter("depart@exemple.fr", MOT_DE_PASSE, SiteWeb.ORIGINE));

    HttpResponse<String> desactivation = modifier("DELETE", PROFIL, null, cookie);

    assertThat(desactivation.statusCode()).isEqualTo(204);
    verifierCookieEfface(desactivation);
    verifierSessionFermee(cookie);
    verifierSessionFermee(autreAppareil);
  }

  /** Session expiree : 401, pour que le site ramene a la connexion, et jamais 403. */
  @Test
  void un_cookie_expire_ou_inconnu_repond_401_meme_pour_une_modification() throws Exception {
    String cookie = ouvrirSession("expire@exemple.fr");
    String csrf = site.jetonCsrf(cookie);
    Long utilisateurId =
        utilisateurRepository.trouverParEmail("expire@exemple.fr").orElseThrow().getId();
    jetonRepository.supprimerParEmpreinte(jetonService.empreinte(cookie));
    jetonRepository.sauvegarder(
        new Jeton(
            utilisateurId,
            jetonService.empreinte(cookie),
            Instant.now().minusSeconds(7200),
            Instant.now().minusSeconds(60)));

    assertThat(modifier(cookie, csrf, SiteWeb.ORIGINE).statusCode()).isEqualTo(401);
    verifierSessionFermee(cookie);
    verifierSessionFermee("inconnu");
  }

  /** Swagger et les outils : pas de cookie, donc rien qu'un autre site puisse detourner. */
  @Test
  void l_en_tete_authorization_reste_accepte_sans_csrf_et_l_emporte_sur_le_cookie()
      throws Exception {
    String jeton = comptes.inscrireEtConnecter("outil@exemple.fr", "CLIENT");

    HttpResponse<String> reponse =
        new RequetesHttp(port)
            .envoyer("PUT", PROFIL, MODIFICATION.formatted("outil@exemple.fr"), jeton);

    assertThat(reponse.statusCode()).isEqualTo(200);
    assertThat(
            new RequetesHttp(port).envoyer("GET", "/api/auth/session", null, "faux").statusCode())
        .isEqualTo(401);
  }

  private String ouvrirSession(String email) throws Exception {
    comptes.inscrireEtConnecter(email, "CLIENT");
    return site.cookie(site.connecter(email, MOT_DE_PASSE, SiteWeb.ORIGINE));
  }

  private HttpResponse<String> modifier(String cookie, String csrf, String origine)
      throws Exception {
    String corps = MODIFICATION.formatted("csrf@exemple.fr");
    return site.envoyer("PUT", PROFIL, corps, cookie, csrf, origine);
  }

  private HttpResponse<String> modifier(String methode, String chemin, String corps, String cookie)
      throws Exception {
    return site.envoyer(methode, chemin, corps, cookie, site.jetonCsrf(cookie), SiteWeb.ORIGINE);
  }

  private String nom(String email) {
    return utilisateurRepository.trouverParEmail(email).orElseThrow().getNom();
  }

  private void verifierCookieEfface(HttpResponse<String> reponse) {
    assertThat(reponse.headers().firstValue("Set-Cookie").orElseThrow())
        .startsWith("__Host-bahi27_session=;")
        .contains("Max-Age=0");
  }

  private void verifierSessionFermee(String cookie) throws Exception {
    assertThat(site.envoyer("GET", "/api/auth/session", null, cookie, null, null).statusCode())
        .isEqualTo(401);
  }
}
