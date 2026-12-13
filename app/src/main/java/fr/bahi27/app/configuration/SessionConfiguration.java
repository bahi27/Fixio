package fr.bahi27.app.configuration;

import fr.bahi27.web.common.CookieSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cookie de session du site : securise partout sauf en developpement, servi en HTTP simple. */
@Configuration
public class SessionConfiguration {

  @Bean
  public CookieSession cookieSession(
      @Value("${bahi27.securite.cookie-securise}") boolean securise) {
    return new CookieSession(securise);
  }
}
