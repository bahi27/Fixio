package fr.bahi27.app.security;

import fr.bahi27.domain.common.LimiteDebit;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.AdresseVisiteur;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;

/** Choisit la limite qui s'applique a une requete, et le visiteur a qui la compter. */
@Component
public class LimitesApi {

  private static final RequestMatcher CONNEXION = post("/api/auth/connexion");
  private static final RequestMatcher INSCRIPTION =
      new OrRequestMatcher(post("/api/auth/inscription"), post("/api/auth/invitation/acceptation"));

  /** Routes qui envoient un email ou consomment le jeton d'un lien recu par email. */
  private static final RequestMatcher COURRIEL =
      new OrRequestMatcher(
          post("/api/auth/mot-de-passe-oublie"),
          post("/api/auth/reinitialisation"),
          post("/api/auth/confirmation-email"),
          post("/api/utilisateurs/moi/confirmation-email"),
          post("/api/utilisateurs/moi/email"));

  /** Envoi d'un message dans la conversation d'une mission (client ou artisan). */
  private static final RequestMatcher MESSAGE = post("/api/*/moi/missions/*/messages");

  private final LimiteDebit connexion;
  private final LimiteDebit inscription;
  private final LimiteDebit courriel;
  private final LimiteDebit message;
  private final LimiteDebit api;

  public LimitesApi(
      @Value("${bahi27.limites.connexions-par-minute}") int connexions,
      @Value("${bahi27.limites.inscriptions-par-heure}") int inscriptions,
      @Value("${bahi27.limites.courriels-par-heure}") int courriels,
      @Value("${bahi27.limites.messages-par-heure}") int messages,
      @Value("${bahi27.limites.requetes-par-minute}") int requetes) {
    this.connexion = new LimiteDebit("connexion", connexions, Duration.ofMinutes(1));
    this.inscription = new LimiteDebit("inscription", inscriptions, Duration.ofHours(1));
    this.courriel = new LimiteDebit("courriel", courriels, Duration.ofHours(1));
    this.message = new LimiteDebit("message", messages, Duration.ofHours(1));
    this.api = new LimiteDebit("api", requetes, Duration.ofMinutes(1));
  }

  LimiteDebit limite(HttpServletRequest requete) {
    if (CONNEXION.matches(requete)) {
      return connexion;
    }
    if (COURRIEL.matches(requete)) {
      return courriel;
    }
    if (MESSAGE.matches(requete)) {
      return message;
    }
    return INSCRIPTION.matches(requete) ? inscription : api;
  }

  /** Requetes ordinaires et messages se comptent par utilisateur ; le reste, par adresse. */
  String visiteur(HttpServletRequest requete, LimiteDebit limite) {
    Object utilisateur = requete.getAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR);
    boolean parCompte = limite == api || limite == message;
    if (parCompte && utilisateur instanceof Utilisateur connecte) {
      return "utilisateur:" + connecte.getId();
    }
    return "ip:" + AdresseVisiteur.cle(requete.getRemoteAddr());
  }

  private static RequestMatcher post(String chemin) {
    return PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, chemin);
  }
}
