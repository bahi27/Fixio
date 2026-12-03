package fr.bahi27.app.security;

import fr.bahi27.app.configuration.OriginesAutorisees;
import fr.bahi27.application.user.AuthentificationService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.ExceptionHandlingConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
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
      CorsConfigurationSource originesCors,
      @Value("${bahi27.securite.documentation-publique:false}") boolean documentationPublique)
      throws Exception {
    ReponsesErreur erreurs = new ReponsesErreur(objectMapper);
    http.csrf(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .cors(cors -> cors.configurationSource(originesCors))
        .headers(EntetesSecurite::configurer)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            requetes -> autoriser(requetes, RoutesPubliques.motifs(documentationPublique)))
        .exceptionHandling(gestion -> traduireRefus(gestion, erreurs))
        .addFilterBefore(
            new JetonAuthenticationFilter(authentificationService),
            UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  /**
   * Seules les origines configurees peuvent appeler l'API depuis un autre site. Aucun identifiant
   * n'est partage entre origines : le site et l'API sont servis sous la meme.
   */
  @Bean
  public CorsConfigurationSource originesCors(
      @Value("${bahi27.securite.origines-autorisees}") String origines) {
    CorsConfiguration regles = new CorsConfiguration();
    regles.setAllowedOrigins(OriginesAutorisees.lire(origines));
    regles.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
    regles.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
    regles.setAllowCredentials(false);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", regles);
    return source;
  }

  private static void autoriser(
      AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
          requetes,
      List<String> routesPubliques) {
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
        .authenticated();
  }

  /** 401 et 403 au format d'erreur unique de l'application. */
  private static void traduireRefus(
      ExceptionHandlingConfigurer<HttpSecurity> gestion, ReponsesErreur erreurs) {
    gestion
        .authenticationEntryPoint(
            (requete, reponse, refus) ->
                erreurs.ecrire(
                    requete, reponse, HttpStatus.UNAUTHORIZED, "Authentification requise"))
        .accessDeniedHandler(
            (requete, reponse, refus) ->
                erreurs.ecrire(requete, reponse, HttpStatus.FORBIDDEN, "Acces refuse"));
  }
}
