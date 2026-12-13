package fr.bahi27.app.security;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.web.common.UtilisateurCourant;
import fr.bahi27.web.user.SessionController;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Empeche un autre site d'agir a la place d'un visiteur connecte : le navigateur joint le cookie
 * tout seul, il faut donc prouver que la requete vient bien de notre site.
 *
 * <p>Une modification faite avec le cookie doit porter une origine de la liste blanche et le jeton
 * CSRF de la session. La connexion du site, qui n'a pas encore de session, doit porter l'origine.
 * Les outils qui envoient l'en-tete Authorization ne sont pas concernes.
 */
public class ProtectionCsrfFilter extends OncePerRequestFilter {

  public static final String ENTETE_CSRF = "X-CSRF-Token";

  private static final Logger log = LoggerFactory.getLogger(ProtectionCsrfFilter.class);

  private static final Set<String> LECTURES = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

  private final AuthentificationService authentificationService;
  private final List<String> origines;
  private final ReponsesErreur erreurs;

  ProtectionCsrfFilter(
      AuthentificationService authentificationService,
      List<String> origines,
      ReponsesErreur erreurs) {
    this.authentificationService = authentificationService;
    this.origines = List.copyOf(origines);
    this.erreurs = erreurs;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest requete) {
    return LECTURES.contains(requete.getMethod());
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest requete, HttpServletResponse reponse, FilterChain chaine)
      throws ServletException, IOException {
    if (estAcceptee(requete)) {
      chaine.doFilter(requete, reponse);
      return;
    }
    log.warn("Requete refusee par la protection CSRF sur {}", requete.getRequestURI());
    erreurs.ecrire(
        requete,
        reponse,
        HttpStatus.FORBIDDEN,
        "Action refusée par sécurité : rechargez la page et réessayez");
  }

  private boolean estAcceptee(HttpServletRequest requete) {
    String origine = requete.getHeader(HttpHeaders.ORIGIN);
    boolean origineConnue = origine != null && origines.contains(origine);
    if (RoutesPubliques.estPublique(requete.getServletPath(), false)) {
      return requete.getHeader(SessionController.ENTETE_CLIENT) == null || origineConnue;
    }
    boolean sessionDuSite = requete.getAttribute(UtilisateurCourant.ATTRIBUT_SESSION_SITE) != null;
    return !sessionDuSite || (origineConnue && jetonValide(requete));
  }

  private boolean jetonValide(HttpServletRequest requete) {
    Object jeton = requete.getAttribute(UtilisateurCourant.ATTRIBUT_JETON);
    return jeton instanceof String valeur
        && authentificationService.jetonCsrfValide(valeur, requete.getHeader(ENTETE_CSRF));
  }
}
