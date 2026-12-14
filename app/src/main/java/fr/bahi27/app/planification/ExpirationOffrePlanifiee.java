package fr.bahi27.app.planification;

import fr.bahi27.application.request.ExpirationOffreService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fait passer a EXPIREE les offres en attente dont la date est depassee, a intervalle fixe. */
@Component
public class ExpirationOffrePlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(ExpirationOffrePlanifiee.class);

  private static final String NOM = "expiration-offres";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofMinutes(9);

  private final ExpirationOffreService expirationOffreService;
  private final ExecutionUnique executionUnique;

  public ExpirationOffrePlanifiee(
      ExpirationOffreService expirationOffreService, ExecutionUnique executionUnique) {
    this.expirationOffreService = expirationOffreService;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.offres.expiration-delai-ms:600000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::expirer);
  }

  public void expirer() {
    int expirees = expirationOffreService.expirerLesOffresEchues();
    JOURNAL.info("Expiration des offres terminee : {} offre(s) expiree(s)", expirees);
  }
}
