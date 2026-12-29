package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.NotificationService;
import fr.bahi27.application.request.AttributionService;
import fr.bahi27.application.request.DemandeArtisanService;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.request.ExpirationOffreService;
import fr.bahi27.application.request.ModerationDemandeService;
import fr.bahi27.application.request.OffreArtisanService;
import fr.bahi27.application.request.OffreClientService;
import fr.bahi27.application.request.PieceJointeService;
import fr.bahi27.application.request.PublicationDemandeService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.common.Antivirus;
import fr.bahi27.domain.common.Audit;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.FileStorage;
import fr.bahi27.domain.request.OffreRepository;
import fr.bahi27.domain.request.PieceJointeRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les services des demandes et des offres avec leurs implementations concretes. */
@Configuration
public class RequestConfiguration {

  @Bean
  public DemandeService demandeService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      AdresseService adresseService,
      CatalogueService catalogueService,
      Transaction transaction) {
    return new DemandeService(
        demandeRepository, offreRepository, adresseService, catalogueService, transaction);
  }

  @Bean
  public PublicationDemandeService publicationDemandeService(
      DemandeService demandeService,
      ProfilArtisanService profilArtisanService,
      NotificationService notificationService) {
    return new PublicationDemandeService(demandeService, profilArtisanService, notificationService);
  }

  @Bean
  public DemandeArtisanService demandeArtisanService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      ProfilArtisanService profilArtisanService) {
    return new DemandeArtisanService(demandeRepository, offreRepository, profilArtisanService);
  }

  @Bean
  public PieceJointeService pieceJointeService(
      DemandeService demandeService,
      DemandeArtisanService demandeArtisanService,
      PieceJointeRepository pieceJointeRepository,
      FileStorage fileStorage,
      Transaction transaction,
      Antivirus antivirus) {
    return new PieceJointeService(
        demandeService,
        demandeArtisanService,
        pieceJointeRepository,
        fileStorage,
        transaction,
        antivirus);
  }

  @Bean
  public OffreArtisanService offreArtisanService(
      DemandeArtisanService demandeArtisanService,
      OffreRepository offreRepository,
      Transaction transaction,
      NotificationService notificationService) {
    return new OffreArtisanService(
        demandeArtisanService, offreRepository, transaction, notificationService);
  }

  @Bean
  public OffreClientService offreClientService(
      DemandeService demandeService,
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      ProfilArtisanService profilArtisanService,
      Transaction transaction) {
    return new OffreClientService(
        demandeService, demandeRepository, offreRepository, profilArtisanService, transaction);
  }

  @Bean
  public AttributionService attributionService(
      DemandeRepository demandeRepository, OffreRepository offreRepository) {
    return new AttributionService(demandeRepository, offreRepository);
  }

  @Bean
  public ExpirationOffreService expirationOffreService(
      OffreRepository offreRepository, Transaction transaction) {
    return new ExpirationOffreService(offreRepository, transaction);
  }

  @Bean
  public ModerationDemandeService moderationDemandeService(
      DemandeRepository demandeRepository,
      OffreRepository offreRepository,
      Audit audit,
      Transaction transaction) {
    return new ModerationDemandeService(demandeRepository, offreRepository, audit, transaction);
  }
}
