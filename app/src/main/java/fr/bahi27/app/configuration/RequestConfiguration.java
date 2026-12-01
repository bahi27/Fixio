package fr.bahi27.app.configuration;

import fr.bahi27.application.catalog.CatalogueService;
import fr.bahi27.application.request.DemandeService;
import fr.bahi27.application.user.AdresseService;
import fr.bahi27.domain.common.Transaction;
import fr.bahi27.domain.request.DemandeRepository;
import fr.bahi27.domain.request.OffreRepository;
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
}
