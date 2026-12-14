package fr.bahi27.app.planification;

import fr.bahi27.application.request.ExpirationDemandeService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Annule les demandes publiees perimees (date passee ou sans changement depuis longtemps). */
@Component
public class ExpirationDemandePlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(ExpirationDemandePlanifiee.class);

  private static final String NOM = "expiration-demandes";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofMinutes(55);

  private final ExpirationDemandeService service;
  private final ExecutionUnique executionUnique;

  public ExpirationDemandePlanifiee(
      ExpirationDemandeService service, ExecutionUnique executionUnique) {
    this.service = service;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.demandes.expiration-delai-ms:3600000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::expirer);
  }

  public void expirer() {
    int expirees = service.expirerLesDemandesAnciennes();
    JOURNAL.info("Expiration des demandes terminee : {} demande(s) annulee(s)", expirees);
  }
}
