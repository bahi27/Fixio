package fr.bahi27.app.security;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.domain.user.Utilisateur;
import fr.bahi27.web.common.UtilisateurCourant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Place dans le contexte Spring Security l'utilisateur porteur du jeton.
 *
 * <p>Sans jeton valide le contexte reste vide : Spring Security repond alors 401.
 */
public class JetonAuthenticationFilter extends OncePerRequestFilter {

  private static final String PREFIXE_JETON = "Bearer ";

  private final AuthentificationService authentificationService;

  public JetonAuthenticationFilter(AuthentificationService authentificationService) {
    this.authentificationService = authentificationService;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String jeton = extraireJeton(request.getHeader("Authorization"));
    Optional<Utilisateur> utilisateur = authentificationService.authentifier(jeton);
    utilisateur.ifPresent(trouve -> declarerAuthentifie(request, trouve, jeton));
    chain.doFilter(request, response);
  }

  private void declarerAuthentifie(
      HttpServletRequest request, Utilisateur utilisateur, String jeton) {
    UsernamePasswordAuthenticationToken authentification =
        UsernamePasswordAuthenticationToken.authenticated(
            utilisateur,
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + utilisateur.getRole().name())));
    SecurityContextHolder.getContext().setAuthentication(authentification);
    // les controllers lisent ce meme utilisateur sans dependre de Spring Security
    request.setAttribute(UtilisateurCourant.ATTRIBUT_UTILISATEUR, utilisateur);
    request.setAttribute(UtilisateurCourant.ATTRIBUT_JETON, jeton);
  }

  private static String extraireJeton(String enteteAuthorization) {
    if (enteteAuthorization == null || !enteteAuthorization.startsWith(PREFIXE_JETON)) {
      return null;
    }
    return enteteAuthorization.substring(PREFIXE_JETON.length()).trim();
  }
}
