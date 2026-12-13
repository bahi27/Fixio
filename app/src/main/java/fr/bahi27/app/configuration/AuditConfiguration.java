package fr.bahi27.app.configuration;

import fr.bahi27.application.audit.JournalAuditService;
import fr.bahi27.domain.common.Audit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Branche la consultation du journal d'audit sur son implementation en base. */
@Configuration
public class AuditConfiguration {

  @Bean
  public JournalAuditService journalAuditService(Audit audit) {
    return new JournalAuditService(audit);
  }
}
