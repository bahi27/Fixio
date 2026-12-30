package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.InvitationArtisanService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.application.notification.LiensApplication;
import fr.bahi27.application.user.ConfirmationEmailService;
import fr.bahi27.application.user.InscriptionService;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.catalog.InvitationArtisanRepository;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.user.JetonService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les services du catalogue avec leurs implementations concretes. */
@Configuration
public class CatalogueConfiguration {

  @Bean
  public CatalogueService catalogueService(
      CategorieMetierRepository categorieMetierRepository,
      SpecialiteRepository specialiteRepository,
      Transaction transaction) {
    return new CatalogueService(categorieMetierRepository, specialiteRepository, transaction);
  }

  @Bean
  public ProfilArtisanService profilArtisanService(
      ProfilArtisanRepository profilArtisanRepository,
      SpecialiteRepository specialiteRepository,
      VerificationEntreprise verificationEntreprise) {
    return new ProfilArtisanService(
        profilArtisanRepository, specialiteRepository, verificationEntreprise);
  }

  @Bean
  public InvitationArtisanService invitationArtisanService(
      InvitationArtisanRepository invitationRepository,
      ProfilArtisanService profilArtisanService,
      InscriptionService inscriptionService,
      ConfirmationEmailService confirmationEmailService,
      JetonService jetonService,
      LiensApplication liens,
      Transaction transaction) {
    return new InvitationArtisanService(
        invitationRepository,
        profilArtisanService,
        inscriptionService,
        confirmationEmailService,
        jetonService,
        liens,
        transaction);
  }
}
