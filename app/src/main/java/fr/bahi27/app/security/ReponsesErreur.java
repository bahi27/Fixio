package fr.bahi27.app.security;

import fr.bahi27.web.common.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;

/** Ecrit une erreur au format unique de l'application depuis un filtre, avant tout controller. */
final class ReponsesErreur {

  private final ObjectMapper objectMapper;

  ReponsesErreur(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  void ecrire(
      HttpServletRequest requete, HttpServletResponse reponse, HttpStatus statut, String message)
      throws IOException {
    reponse.setStatus(statut.value());
    reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
    reponse.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(
        reponse.getOutputStream(),
        ErrorResponse.of(
            statut.value(), statut.getReasonPhrase(), message, requete.getRequestURI()));
  }
}
