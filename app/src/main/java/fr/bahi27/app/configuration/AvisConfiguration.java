package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.ParticipationMission;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.review.AvisService;
import fr.bahi27.application.review.ModerationAvisService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.review.AvisRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les avis et le service qui retrouve les participants d'une mission. */
@Configuration
public class AvisConfiguration {

  @Bean
  public ParticipationMission participationMission(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService) {
    return new ParticipationMission(missionRepository, attributionService, profilArtisanService);
  }

  @Bean
  public AvisService avisService(
      AvisRepository avisRepository,
      ProfilArtisanRepository profilArtisanRepository,
      ParticipationMission participationMission,
      Transaction transaction,
      NotificationService notificationService) {
    return new AvisService(
        avisRepository,
        profilArtisanRepository,
        participationMission,
        transaction,
        notificationService);
  }

  @Bean
  public ModerationAvisService moderationAvisService(
      AvisRepository avisRepository,
      AvisService avisService,
      Audit audit,
      Transaction transaction) {
    return new ModerationAvisService(avisRepository, avisService, audit, transaction);
  }
}
