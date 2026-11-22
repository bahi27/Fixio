package fr.bahi27.app.planification;

import fr.bahi27.application.user.NettoyageJetonService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Efface periodiquement les jetons perimes : la table ne grossit pas sans fin. */
@Component
public class NettoyageJetonPlanifie {

  private static final Logger JOURNAL = LoggerFactory.getLogger(NettoyageJetonPlanifie.class);

  private final NettoyageJetonService nettoyageJetonService;

  public NettoyageJetonPlanifie(NettoyageJetonService nettoyageJetonService) {
    this.nettoyageJetonService = nettoyageJetonService;
  }

  @Scheduled(fixedDelayString = "${bahi27.jetons.nettoyage-delai-ms:3600000}")
  public void nettoyer() {
    nettoyageJetonService.supprimerExpires();
    JOURNAL.info("Nettoyage des jetons expires termine");
  }
}
