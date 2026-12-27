package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.mission.AccueilService;
import fr.bahi27.application.mission.AdministrationMissionService;
import fr.bahi27.application.mission.MissionArtisanService;
import fr.bahi27.application.mission.MissionClientService;
import fr.bahi27.application.mission.MissionService;
import fr.bahi27.application.mission.ReglesPaiement;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.application.user.ProfilService;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.mission.MissionRepository;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.OffreRepository;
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
      Transaction transaction,
      NotificationService notificationService) {
    return new MissionService(
        missionRepository, offreClientService, adresseService, transaction, notificationService);
  }

  @Bean
  public AccueilService accueilService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      MissionRepository missionRepository,
      ProfilArtisanRepository profilArtisanRepository,
      ProfilArtisanService profilArtisanService,
      DemandeArtisanService demandeArtisanService,
      Transaction transaction) {
    return new AccueilService(
        demandeRepository,
        offreRepository,
        missionRepository,
        profilArtisanRepository,
        profilArtisanService,
        demandeArtisanService,
        transaction);
  }

  @Bean
  public MissionClientService missionClientService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService,
      ProfilService profilService,
      Transaction transaction,
      NotificationService notificationService,
      ReglesPaiement reglesPaiement) {
    return new MissionClientService(
        missionRepository,
        attributionService,
        profilArtisanService,
        profilService,
        transaction,
        notificationService,
        reglesPaiement);
  }

  @Bean
  public MissionArtisanService missionArtisanService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      ProfilArtisanService profilArtisanService,
      ProfilService profilService,
      Transaction transaction,
      NotificationService notificationService,
      ReglesPaiement reglesPaiement) {
    return new MissionArtisanService(
        missionRepository,
        attributionService,
        profilArtisanService,
        profilService,
        transaction,
        notificationService,
        reglesPaiement);
  }

  @Bean
  public AdministrationMissionService administrationMissionService(
      MissionRepository missionRepository,
      AttributionService attributionService,
      Audit audit,
      Transaction transaction,
      NotificationService notificationService,
      ReglesPaiement reglesPaiement) {
    return new AdministrationMissionService(
        missionRepository,
        attributionService,
        audit,
        transaction,
        notificationService,
        reglesPaiement);
  }
}
