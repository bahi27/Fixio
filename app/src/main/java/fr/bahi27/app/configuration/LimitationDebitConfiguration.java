package fr.bahi27.app.configuration;

import fr.bahi27.domain.common.LimiteurDebit;
import fr.bahi27.web.common.LimiteurDebitMemoire;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Compteurs en memoire : une seule instance de l'application (docs/mise-en-production.md). */
@Configuration
public class LimitationDebitConfiguration {

  @Bean
  public LimiteurDebit limiteurDebit() {
    return new LimiteurDebitMemoire(Clock.systemUTC());
  }
}
