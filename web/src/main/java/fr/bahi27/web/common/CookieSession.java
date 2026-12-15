package fr.bahi27.web.common;

import fr.bahi27.application.user.ConnexionService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Optional;
import org.springframework.http.ResponseCookie;

/**
 * Cookie qui porte la session du site. Aucun script ne peut le lire (HttpOnly) et il n'est jamais
 * envoye depuis un autre site (SameSite=Strict).
 *
 * <p>En production, le prefixe {@code __Host-} fait refuser par le navigateur tout cookie du meme
 * nom pose sans HTTPS ou par un sous-domaine.
 */
public class CookieSession {

  private static final String NOM = "bahi27_session";
  private static final String PREFIXE_SECURISE = "__Host-";

  private final boolean securise;
  private final String nom;

  public CookieSession(boolean securise) {
    this.securise = securise;
    this.nom = securise ? PREFIXE_SECURISE + NOM : NOM;
  }

  public String creer(String jeton) {
    return cookie(jeton, Duration.ofHours(ConnexionService.DUREE_JETON_HEURES));
  }

  public String effacer() {
    return cookie("", Duration.ZERO);
  }

  public Optional<String> lire(HttpServletRequest requete) {
    Cookie[] cookies = requete.getCookies();
    if (cookies != null) {
      for (Cookie cookie : cookies) {
        if (nom.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
          return Optional.of(cookie.getValue());
        }
      }
    }
    return Optional.empty();
  }

  private String cookie(String valeur, Duration duree) {
    return ResponseCookie.from(nom, valeur)
        .httpOnly(true)
        .secure(securise)
        .sameSite("Strict")
        .path("/")
        .maxAge(duree)
        .build()
        .toString();
  }
}
