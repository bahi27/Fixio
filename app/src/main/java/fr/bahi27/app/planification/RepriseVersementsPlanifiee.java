package fr.bahi27.app.planification;

import fr.bahi27.application.payment.VersementService;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Reprend les versements aux artisans : echecs, comptes devenus actifs, reservations perimees. Une
 * seule instance par periode, grace au verrou en base ; la cle d'idempotence de chaque transfert
 * evite un double versement si deux tentatives se croisent malgre tout.
 */
@Component
public class RepriseVersementsPlanifiee {

  private static final Logger JOURNAL = LoggerFactory.getLogger(RepriseVersementsPlanifiee.class);

  private static final String NOM = "reprise-versements";

  /** Un peu moins que la periode par defaut : une seule instance travaille par periode. */
  private static final Duration BAIL = Duration.ofMinutes(14);

  private final VersementService versementService;
  private final ExecutionUnique executionUnique;

  public RepriseVersementsPlanifiee(
      VersementService versementService, ExecutionUnique executionUnique) {
    this.versementService = versementService;
    this.executionUnique = executionUnique;
  }

  /** Declenchement planifie : seulement sur l'instance qui obtient le bail. */
  @Scheduled(fixedDelayString = "${bahi27.versements.reprise-delai-ms:900000}")
  public void declencher() {
    executionUnique.executer(NOM, BAIL, this::reprendre);
  }

  public void reprendre() {
    int repris = versementService.reprendre();
    JOURNAL.info("Reprise des versements terminee : {} versement(s) tente(s)", repris);
  }
}
