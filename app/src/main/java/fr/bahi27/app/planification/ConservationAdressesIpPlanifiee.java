package fr.bahi27.app.planification;

import fr.bahi27.application.audit.ConservationAdressesIpService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Oublie chaque jour les adresses IP du journal d'audit plus anciennes que la conservation. */
@Component
public class ConservationAdressesIpPlanifiee {

  private static final Logger JOURNAL =
      LoggerFactory.getLogger(ConservationAdressesIpPlanifiee.class);

  private static final String NOM = "conservation-adresses-ip";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofHours(23);

  private final ConservationAdressesIpService service;
  private final ExecutionUnique executionUnique;

  public ConservationAdressesIpPlanifiee(
      ConservationAdressesIpService service, ExecutionUnique executionUnique) {
    this.service = service;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.audit.purge-ip-delai-ms:86400000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::appliquer);
  }

  public void appliquer() {
    int oubliees = service.appliquer();
    JOURNAL.info("Conservation du journal d'audit : {} adresse(s) IP oubliee(s)", oubliees);
  }
}
