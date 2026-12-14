package fr.bahi27.app.planification;

import fr.bahi27.application.user.NettoyageJetonService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Efface periodiquement les jetons perimes : la table ne grossit pas sans fin. */
@Component
public class NettoyageJetonPlanifie {

  private static final Logger JOURNAL = LoggerFactory.getLogger(NettoyageJetonPlanifie.class);

  private static final String NOM = "nettoyage-jetons";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofMinutes(55);

  private final NettoyageJetonService nettoyageJetonService;
  private final ExecutionUnique executionUnique;

  public NettoyageJetonPlanifie(
      NettoyageJetonService nettoyageJetonService, ExecutionUnique executionUnique) {
    this.nettoyageJetonService = nettoyageJetonService;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.jetons.nettoyage-delai-ms:3600000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::nettoyer);
  }

  public void nettoyer() {
    nettoyageJetonService.supprimerExpires();
    JOURNAL.info("Nettoyage des jetons expires termine");
  }
}
