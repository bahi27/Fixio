package fr.bahi27.app.security;

import fr.bahi27.application.user.AuthentificationService;
import fr.bahi27.web.common.ErrorResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * Chaine de securite : refus par defaut, liste blanche explicite, jeton opaque.
 *
 * <p>Toute route non listee dans {@link RoutesPubliques} exige un jeton valide.
 */
@Configuration
public class SecurityConfiguration {

  @Bean
  public SecurityFilterChain chaineDeSecurite(
      HttpSecurity http,
      AuthentificationService authentificationService,
      ObjectMapper objectMapper,
      @Value("${bahi27.securite.documentation-publique:false}") boolean documentationPublique)
      throws Exception {
    List<String> routesPubliques = RoutesPubliques.motifs(documentationPublique);
    http.csrf(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            requetes ->
                requetes
                    .requestMatchers(routesPubliques.toArray(String[]::new))
                    .permitAll()
                    .requestMatchers("/api/utilisateurs/moi", "/api/utilisateurs/moi/**")
                    .hasAnyRole("CLIENT", "ARTISAN")
                    .requestMatchers("/api/clients/moi", "/api/clients/moi/**")
                    .hasRole("CLIENT")
                    .requestMatchers("/api/artisans/moi", "/api/artisans/moi/**")
                    .hasRole("ARTISAN")
                    .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(
            gestion ->
                gestion
                    .authenticationEntryPoint(entreeNonAutorise(objectMapper))
                    .accessDeniedHandler(accesRefuse(objectMapper)))
        .addFilterBefore(
            new JetonAuthenticationFilter(authentificationService),
            UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  /** 401 au format d'erreur unique de l'application. */
  private static AuthenticationEntryPoint entreeNonAutorise(ObjectMapper objectMapper) {
    return (requete, reponse, exception) ->
        ecrireErreur(
            reponse,
            objectMapper,
            HttpStatus.UNAUTHORIZED,
            "Authentification requise",
            requete.getRequestURI());
  }

  /** 403 au format d'erreur unique de l'application. */
  private static AccessDeniedHandler accesRefuse(ObjectMapper objectMapper) {
    return (requete, reponse, exception) ->
        ecrireErreur(
            reponse, objectMapper, HttpStatus.FORBIDDEN, "Acces refuse", requete.getRequestURI());
  }

  private static void ecrireErreur(
      jakarta.servlet.http.HttpServletResponse reponse,
      ObjectMapper objectMapper,
      HttpStatus statut,
      String message,
      String chemin)
      throws IOException {
    reponse.setStatus(statut.value());
    reponse.setContentType(MediaType.APPLICATION_JSON_VALUE);
    reponse.setCharacterEncoding("UTF-8");
    objectMapper.writeValue(
        reponse.getOutputStream(),
        ErrorResponse.of(statut.value(), statut.getReasonPhrase(), message, chemin));
  }
}
