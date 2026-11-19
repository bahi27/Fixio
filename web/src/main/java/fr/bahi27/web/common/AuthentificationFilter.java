package fr.bahi27.web.common;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.domain.user.Utilisateur;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/** Exige un jeton valide sous /api/ et depose l'utilisateur dans la requete. */
public class AuthentificationFilter extends OncePerRequestFilter {

  public static final String ATTRIBUT_UTILISATEUR = "utilisateurAuthentifie";

  private static final String PREFIXE_JETON = "Bearer ";

  private final AuthentificationService authentificationService;
  private final ObjectMapper objectMapper;

  public AuthentificationFilter(
      AuthentificationService authentificationService, ObjectMapper objectMapper) {
    this.authentificationService = authentificationService;
    this.objectMapper = objectMapper;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return request.getRequestURI().startsWith("/api/auth/");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    Optional<Utilisateur> utilisateur =
        authentificationService.authentifier(extraireJeton(request.getHeader("Authorization")));
    if (utilisateur.isEmpty()) {
      repondreNonAutorise(request, response);
      return;
    }
    request.setAttribute(ATTRIBUT_UTILISATEUR, utilisateur.get());
    chain.doFilter(request, response);
  }

  private static String extraireJeton(String enteteAuthorization) {
    if (enteteAuthorization == null || !enteteAuthorization.startsWith(PREFIXE_JETON)) {
      return null;
    }
    return enteteAuthorization.substring(PREFIXE_JETON.length()).trim();
  }

  private void repondreNonAutorise(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    response.setStatus(HttpStatus.UNAUTHORIZED.value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    ErrorResponse erreur =
        ErrorResponse.of(
            HttpStatus.UNAUTHORIZED.value(),
            HttpStatus.UNAUTHORIZED.getReasonPhrase(),
            "Authentification requise",
            request.getRequestURI());
    objectMapper.writeValue(response.getOutputStream(), erreur);
  }
}
