package fr.bahi27.app.security;

import java.util.ArrayList;
import java.util.List;
import org.springframework.util.AntPathMatcher;

/**
 * Routes accessibles sans jeton.
 *
 * <p>Toute route absente de cette liste est protegee : c'est le refus par defaut.
 */
public final class RoutesPubliques {

  private static final AntPathMatcher MOTIFS = new AntPathMatcher();

  private static final List<String> TOUJOURS_PUBLIQUES =
      List.of(
          "/api/auth/inscription",
          "/api/auth/connexion",
          // Liens recus par email : le jeton du corps fait foi.
          "/api/auth/mot-de-passe-oublie",
          "/api/auth/reinitialisation",
          "/api/auth/confirmation-email",
          // Lien d'invitation recu par SMS : l'artisan n'a pas encore de compte.
          "/api/auth/invitation",
          "/api/auth/invitation/acceptation",
          "/actuator/health",
          "/actuator/health/**",
          "/api/categories",
          "/api/specialites",
          // Webhook du prestataire de paiement : authentifie par sa signature.
          "/api/paiements/webhook");

  // Documentation interactive : jamais ouverte en production.
  private static final List<String> DOCUMENTATION =
      List.of("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**");

  private RoutesPubliques() {}

  /** Motifs a autoriser, selon que la documentation est ouverte ou non. */
  public static List<String> motifs(boolean documentationPublique) {
    if (!documentationPublique) {
      return TOUJOURS_PUBLIQUES;
    }
    List<String> tous = new ArrayList<>(TOUJOURS_PUBLIQUES);
    tous.addAll(DOCUMENTATION);
    return List.copyOf(tous);
  }

  /** Vrai si le chemin fait partie de la liste blanche. */
  public static boolean estPublique(String chemin, boolean documentationPublique) {
    for (String motif : motifs(documentationPublique)) {
      if (MOTIFS.match(motif, chemin)) {
        return true;
      }
    }
    return false;
  }
}
