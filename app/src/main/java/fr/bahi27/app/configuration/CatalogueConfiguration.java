package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.catalog.ProfilArtisanService;
import fr.bahi27.domain.catalog.CategorieMetierRepository;
import fr.bahi27.domain.catalog.ProfilArtisanRepository;
import fr.bahi27.domain.catalog.SpecialiteRepository;
import fr.bahi27.domain.catalog.VerificationEntreprise;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Assemble les services du catalogue avec leurs implementations concretes. */
@Configuration
public class CatalogueConfiguration {

  @Bean
  public CatalogueService catalogueService(
      CategorieMetierRepository categorieMetierRepository,
      SpecialiteRepository specialiteRepository) {
    return new CatalogueService(categorieMetierRepository, specialiteRepository);
  }

  @Bean
  public ProfilArtisanService profilArtisanService(
      ProfilArtisanRepository profilArtisanRepository,
      SpecialiteRepository specialiteRepository,
      VerificationEntreprise verificationEntreprise) {
    return new ProfilArtisanService(
        profilArtisanRepository, specialiteRepository, verificationEntreprise);
  }
}
