package fr.bahi27.app.configuration;

import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.storage.antivirus.AntivirusClamav;
import fr.bahi27.storage.antivirus.AntivirusInactif;
import java.time.Duration;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Analyse antivirus des envois : clamd en TCP, ou aucune analyse sur choix explicite. */
@Configuration
public class AntivirusConfiguration {

  private static final Logger JOURNAL = LoggerFactory.getLogger(AntivirusConfiguration.class);

  @Bean
  public Antivirus antivirus(
      @Value("${bahi27.antivirus.mode}") String mode,
      @Value("${bahi27.clamav.hote}") String hote,
      @Value("${bahi27.clamav.port}") int port,
      @Value("${bahi27.clamav.delai}") Duration delai) {
    if (mode.strip().toLowerCase(Locale.ROOT).equals("clamav")) {
      JOURNAL.info("Analyse antivirus des envois par clamd ({}:{})", hote, port);
      return new AntivirusClamav(hote, port, delai);
    }
    JOURNAL.warn("Analyse antivirus des envois desactivee (BAHI27_ANTIVIRUS_MODE=inactif)");
    return new AntivirusInactif();
  }
}
