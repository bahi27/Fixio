package fr.bahi27.app.configuration;

import fr.bahi27.application.audit.ConservationAdressesIpService;
import fr.bahi27.application.audit.JournalAuditService;
import fr.bahi27.domain.common.Audit;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Branche la consultation du journal d'audit sur son implementation en base. */
@Configuration
public class AuditConfiguration {

  @Bean
  public JournalAuditService journalAuditService(Audit audit) {
    return new JournalAuditService(audit);
  }

  @Bean
  public ConservationAdressesIpService conservationAdressesIpService(
      Audit audit, @Value("${bahi27.audit.conservation-ip}") Duration conservation) {
    return new ConservationAdressesIpService(audit, conservation, Clock.systemUTC());
  }
}
