package fr.bahi27.app.planification;

import fr.bahi27.application.request.ExpirationOffreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fait passer a EXPIREE les offres en attente dont la date est depassee, a intervalle fixe. */
@Component
public class ExpirationOffrePlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(ExpirationOffrePlanifiee.class);

  private final ExpirationOffreService expirationOffreService;

  public ExpirationOffrePlanifiee(ExpirationOffreService expirationOffreService) {
    this.expirationOffreService = expirationOffreService;
  }

  @Scheduled(fixedDelayString = "${bahi27.offres.expiration-delai-ms:600000}")
  public void expirer() {
    int expirees = expirationOffreService.expirerLesOffresEchues();
    JOURNAL.info("Expiration des offres terminee : {} offre(s) expiree(s)", expirees);
  }
}
