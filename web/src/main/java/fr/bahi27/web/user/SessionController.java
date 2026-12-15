package fr.bahi27.web.user;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.application.user.ConnexionResultat;
import fr.bahi27.application.user.ConnexionService;
import fr.bahi27.web.common.CookieSession;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Session du site par cookie. Les outils (Swagger) gardent le jeton dans l'en-tete. */
@RestController
public class SessionController {

  /**
   * Le site envoie {@code X-Bahi27-Client: web}. Une page d'un autre site ne peut pas ajouter cet
   * en-tete sans l'accord de CORS : elle ne peut donc pas connecter un visiteur a son insu.
   */
  public static final String ENTETE_CLIENT = "X-Bahi27-Client";

  public static final String CLIENT_WEB = "web";

  private final ConnexionService connexionService;
  private final AuthentificationService authentificationService;
  private final CookieSession cookie;

  public SessionController(
      ConnexionService connexionService,
      AuthentificationService authentificationService,
      CookieSession cookie) {
    this.connexionService = connexionService;
    this.authentificationService = authentificationService;
    this.cookie = cookie;
  }

  @PostMapping(value = "/api/auth/connexion", headers = ENTETE_CLIENT + "=" + CLIENT_WEB)
  public ResponseEntity<SessionReponse> connecterLeSite(
      @Valid @RequestBody ConnexionRequete requete) {
    ConnexionResultat resultat = connexionService.connecter(requete.email(), requete.motDePasse());
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie.creer(resultat.jeton()))
        .body(new SessionReponse(UtilisateurReponse.depuis(resultat.utilisateur())));
  }

  /** Au chargement du site : qui est connecte ? Ouvert a tous les roles, ADMIN compris. */
  @GetMapping("/api/auth/session")
  public SessionReponse consulter(HttpServletRequest requete) {
    return new SessionReponse(UtilisateurReponse.depuis(UtilisateurCourant.depuis(requete)));
  }

  @GetMapping("/api/csrf")
  public JetonCsrfReponse jetonCsrf(HttpServletRequest requete) {
    return new JetonCsrfReponse(
        authentificationService.jetonCsrf(UtilisateurCourant.jeton(requete)));
  }
}
