package fr.bahi27.app.configuration;

import fr.bahi27.application.mission.MissionService;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.MissionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les services des missions avec leurs implementations concretes. */
@Configuration
public class MissionConfiguration {

  @Bean
  public MissionService missionService(
      MissionRepository missionRepository,
      OffreClientService offreClientService,
      AdresseService adresseService,
      Transaction transaction) {
    return new MissionService(missionRepository, offreClientService, adresseService, transaction);
  }
}
