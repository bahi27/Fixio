package fr.bahi27.app.planification;

import fr.bahi27.application.audit.ConservationAdressesIpService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Oublie chaque jour les adresses IP du journal d'audit plus anciennes que la conservation. */
@Component
public class ConservationAdressesIpPlanifiee {

  private static final Logger JOURNAL =
      LoggerFactory.getLogger(ConservationAdressesIpPlanifiee.class);

  private final ConservationAdressesIpService service;

  public ConservationAdressesIpPlanifiee(ConservationAdressesIpService service) {
    this.service = service;
  }

  @Scheduled(fixedDelayString = "${bahi27.audit.purge-ip-delai-ms:86400000}")
  public void appliquer() {
    int oubliees = service.appliquer();
    JOURNAL.info("Conservation du journal d'audit : {} adresse(s) IP oubliee(s)", oubliees);
  }
}
