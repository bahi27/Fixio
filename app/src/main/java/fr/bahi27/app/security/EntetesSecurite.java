package fr.bahi27.app.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/**
 * En-tetes de defense poses sur toutes les reponses.
 *
 * <p>S'y ajoutent les valeurs par defaut de Spring Security : nosniff, aucune mise en cache, et
 * HSTS des que la requete est arrivee en HTTPS (annonce par le proxy).
 */
final class EntetesSecurite {

  static final String POLITIQUE_CONTENU =
      "default-src 'self'; base-uri 'self'; form-action 'self'; object-src 'none';"
          + " frame-ancestors 'none'";

  static final String PERMISSIONS =
      "camera=(), microphone=(), geolocation=(), payment=(), usb=(), browsing-topics=()";

  private EntetesSecurite() {}

  static void configurer(HeadersConfigurer<HttpSecurity> entetes) {
    entetes
        .contentSecurityPolicy(politique -> politique.policyDirectives(POLITIQUE_CONTENU))
        .referrerPolicy(referent -> referent.policy(ReferrerPolicy.SAME_ORIGIN))
        .permissionsPolicyHeader(permissions -> permissions.policy(PERMISSIONS))
        .frameOptions(HeadersConfigurer.FrameOptionsConfig::deny);
  }
}
